package raisetech.StudentManagementSystem.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import raisetech.StudentManagementSystem.controller.converter.StudentConverter;
import raisetech.StudentManagementSystem.data.ApplicationStatus;
import raisetech.StudentManagementSystem.data.Student;
import raisetech.StudentManagementSystem.data.StudentCourse;
import raisetech.StudentManagementSystem.data.StudentCourseStatus;
import raisetech.StudentManagementSystem.domain.StudentDetail;
import raisetech.StudentManagementSystem.exception.InvalidStatusChangeException;
import raisetech.StudentManagementSystem.exception.StudentCourseNotFoundException;
import raisetech.StudentManagementSystem.exception.StudentNotFoundException;
import raisetech.StudentManagementSystem.repository.StudentRepository;

/**
 * 受講生に関する業務処理（検索・新規登録・更新・申込状況の変更）を担当するサービスクラスです。
 * コントローラーからの依頼を受け、リポジトリ（データベース操作）を組み合わせて処理します。
 * コントローラー＝受付係、サービス＝実際の作業をする担当者、リポジトリ＝データベースとやり取りする係、というイメージです。
 */
@Service // Springが管理するサービスとして登録する（コントローラーから自動で使えるようになる）
@RequiredArgsConstructor
public class StudentService {

  // データベースを操作するリポジトリ。一度セットしたら変更しないのでfinalにしている
  private final StudentRepository repository;
  // 受講生とコース情報をStudentDetailの形に変換するConverter（同じくSpringが注入する）
  private final StudentConverter converter;

  /**
   * 受講生の一覧を全件取得し、受講生ごとのコース情報と申込状況をまとめた受講生詳細の一覧として返します。
   *
   * @return 受講生詳細の一覧（全件）
   */
  public List<StudentDetail> searchStudentList() {
    // 【流れ】受講生の全員分 → コースの全員分 → 申込状況の全員分 を取ってきて、converterで受講生ごとにまとめる
    // 全員分の受講生を全件取得する
    List<Student> studentList = repository.search();
    // 全員分のコースを全件取得する（この時点では、いろいろな人のコースが混ざっている）
    List<StudentCourse> studentsCourseList = repository.searchAllStudentCoursesList();
    // 全員分の申込状況を全件取得する
    List<StudentCourseStatus> studentCourseStatusList = repository.searchAllStudentCourseStatusList();
    // converterで、受講生ごとにコース情報と申込状況を紐づけてList<StudentDetail>の形に整える
    return converter.convertStudentDetails(studentList, studentsCourseList, studentCourseStatusList);
  }

  /**
   * 受講生IDをもとに、受講生情報とその受講生に紐づくコース情報と申込状況を検索し、
   * 受講生詳細（StudentDetail）としてまとめて返します。
   * 該当する受講生がいない場合は、NullPointerExceptionになります（今後、404・400に変更する予定）。
   *
   * @param id 検索対象の受講生ID
   * @return 受講生情報とコース情報と申込状況をまとめた受講生詳細
   */
  public StudentDetail searchStudent(Integer id) {
    // 【流れ】受講生を1人探す → その人のコースを探す → その人の申込状況を探す → 1つにまとめて返す
    // ①idに合う受講生を1人探す（いない場合はnullになる）
    Student student = repository.searchStudent(id);
    // ②その受講生のコースだけを探す
    //   ※ student がnullのとき、ここで student.getId() を呼ぶとNullPointerExceptionになる（冒頭の説明のとおり）
    List<StudentCourse> studentsCourseList = repository.searchStudentCourseList(student.getId());
    // ③その受講生が持つコースの申込状況を取得する
    List<StudentCourseStatus> studentCourseStatusList = repository.searchStudentCourseStatusList(student.getId());
    // ④受講生・コース・申込状況を、受講生詳細という1つの入れ物にまとめて返す
    return new StudentDetail(student, studentsCourseList, studentCourseStatusList);
  }

  /**
   * 受講生とコース情報を新規登録し、各コースの申込状況も登録します。
   * 申込状況は、リクエストで送られた値（status）を使わず、必ず仮申込（TEMPORARY）で作ります。
   * 受講生を登録したあと、採番された受講生ID・開始日時（現在日時）・終了日時（1年後）を各コースにセットして登録します。
   * （リクエストで送られた開始日時・終了日時は使わず、Serviceがセットした値で上書きされます）
   * 削除フラグは、リクエストの値にかかわらず未削除（false）で登録されます。
   * 処理の途中でエラーが発生した場合は、すべての登録を取り消します。
   *
   * @param studentDetail 登録する受講生情報とコース情報（申込状況が入っていても無視される）
   * @return 登録後の受講生詳細（採番された受講生idや開始日時、仮申込の申込状況がセットされている）
   */
  @Transactional
  // 全部成功したら確定、途中で失敗したら最初の状態に戻す
  // （受講生だけ登録されて、コースが登録されない状態を防ぐ）
  public StudentDetail registerStudent(StudentDetail studentDetail) {
    // 【流れ】受講生を登録 → 採番されたidを取得 → 各コースにid・開始日時・終了日時をセットして登録
    // 1-1. 受講生詳細から、受講生情報(student)を取り出しておく（この後で何度も使うため）
    Student student = studentDetail.getStudent();

    // 1-2. 新規登録時は、必ず「未削除（false）」にする
    // （SQLでもfalseで登録しているが、返すオブジェクトにも同じ値を入れて、レスポンスとデータベースを一致させる。
    // リクエストでisDeletedにtrueが送られてきても、falseで上書きされる）
    student.setIsDeleted(false);

    // 1-3. 受講生を登録する。登録すると、データベースが決めたid（自動採番）がstudentにセットされる
    repository.registerStudent(student);

    // 2. 申込状況を入れておくための、空のリストを用意する（返す受講生詳細にも入れるため）
    List<StudentCourseStatus> studentCourseStatusList = new ArrayList<>();
    // コース情報を1件ずつ取り出して、同じ処理を繰り返す
    studentDetail.getStudentCourseList().forEach(studentCourse -> {
      // 2-1. コースに、受講生id・開始日時・終了日時をセットする
      initStudentCourse(studentCourse, student.getId());
      // 2-2. 必要な値がそろったコースを、データベースに登録する（登録すると、コースのidが採番される）
      repository.registerStudentCourse(studentCourse);
      // 2-3. 採番されたコースidを使って、仮申込（TEMPORARY）の申込状況を作り、データベースに登録する
      StudentCourseStatus studentCourseStatus = createInitialStatus(studentCourse.getId());
      repository.registerStudentCourseStatus(studentCourseStatus);
      // 2-4. 登録した申込状況を、返す用のリストにためておく
      studentCourseStatusList.add(studentCourseStatus);
    });

    // 3. 登録した申込状況で、受講生詳細の申込状況を置き換えて返す
    //    （リクエストで送られてきた値は、ここで捨てられる）
    studentDetail.setStudentCourseStatusList(studentCourseStatusList);
    return studentDetail;
  }

  /**
   * 新規登録するコース情報に、受講生idと開始日時・終了日時を初期値としてセットします。
   *
   * @param studentCourse 初期値をセットするコース情報
   * @param studentId     コースの持ち主である受講生（登録済みで、idが採番されている）
   */
  private void initStudentCourse(StudentCourse studentCourse, Integer studentId) {
    // (1) 今の日時を1回だけ取得しておく（開始日時と終了日時で同じ「今」を使うため）
    LocalDateTime now = LocalDateTime.now();

    // (2) どの受講生のコースかを示すため、受講生の id をセットする
    studentCourse.setStudentId(studentId);
    // (3) 開始日時に登録時点の日時（今）をセットする
    studentCourse.setCourseStartAt(now);
    // (4) 終了日時に「今から1年後」の日時をセットする（plusYears(1)で1年分進める）
    studentCourse.setCourseEndAt(now.plusYears(1));
  }

  /**
   * 新規登録するコースの、最初の申込状況（仮申込）を作ります。
   *
   * @param studentCourseId 申込状況が紐づくコースのid（登録済みで、idが採番されている）
   * @return 仮申込（TEMPORARY）の申込状況
   */
  private StudentCourseStatus createInitialStatus(Integer studentCourseId) {
    StudentCourseStatus studentCourseStatus = new StudentCourseStatus();
    studentCourseStatus.setStudentCourseId(studentCourseId);
    // 新規登録のときは、必ず仮申込から始める（リクエストの値は使わない）
    studentCourseStatus.setStatus(ApplicationStatus.TEMPORARY);
    return studentCourseStatus;
  }

  /**
   * １人の受講生情報と、その受講生に紐づくコース情報を更新します。
   * 処理の途中でエラーが発生した場合は、すべての更新を取り消します。
   * 受講生は削除フラグ（isDeleted）も含めて更新されるので、trueにすれば、データを消さずに「削除した扱い」にできます（論理削除）。
   * コースは、コース名だけが更新されます（開始日時・終了日時は変わりません）。
   * 申込状況は、このメソッドでは更新されません（変更は updateStudentCourseStatus だけで行います）。
   * 更新の前に、受講生が存在することと、すべてのコースがその受講生のものであることを確認します。
   * 確認に失敗した場合は、何も更新しません。
   *
   * @param studentDetail 更新する受講生情報とコース情報
   * @throws StudentNotFoundException       指定した受講生が存在しない場合
   * @throws StudentCourseNotFoundException その受講生のものではないコースが含まれる場合
   */
  @Transactional // 受講生とコースの更新を1セットとして扱い、途中で失敗したら全部元に戻す
  public void updateStudent(StudentDetail studentDetail) {
    // 【流れ】受講生とコースの確認 → 受講生情報を更新 → コース情報を1件ずつ更新
    // ⓪更新する前に、受講生とコースの持ち主を確認する（問題があれば、ここで例外になる）
    checkUpdateTarget(studentDetail);
    // ①studentDetailからstudentオブジェクトを取り出して受講生情報を更新する（idが一致する受講生が更新される）
    repository.updateStudent(studentDetail.getStudent());
    // ②コース情報の一覧から、拡張for文で1件ずつ取り出して処理する（studentCourseが取り出した1件）
    for (StudentCourse studentCourse : studentDetail.getStudentCourseList()) {
      // ③取り出した1件ごとに repository.updateStudentCourse を呼び、データベースに反映する
      //   （コースごとのidで更新対象を特定する）
      repository.updateStudentCourse(studentCourse);
    }
  }

  /**
   * 更新対象の受講生が存在し、すべてのコースがその受講生のものであることを確認します。
   *
   * @param studentDetail 更新する受講生情報とコース情報
   * @throws StudentNotFoundException       指定した受講生が存在しない場合
   * @throws StudentCourseNotFoundException その受講生のものではないコースが含まれる場合
   */
  private void checkUpdateTarget(StudentDetail studentDetail) {
    Integer studentId = studentDetail.getStudent().getId();
    if (repository.searchStudent(studentId) == null) {
      throw new StudentNotFoundException("受講生ID " + studentId + " の受講生は見つかりません。");
    }

    // その受講生が持つコースのidを集める
    List<Integer> ownCourseIds = repository.searchStudentCourseList(studentId).stream()
        .map(StudentCourse::getId)
        .toList();
    for (StudentCourse studentCourse : studentDetail.getStudentCourseList()) {
      if (!ownCourseIds.contains(studentCourse.getId())) {
        throw new StudentCourseNotFoundException(
            "受講生ID " + studentId + " の受講生に、コースID " + studentCourse.getId()
                + " のコースは見つかりません。");
      }
    }
  }

  /**
   * 指定した受講生のコースの申込状況を、指定した状態に変更します。
   * 変更できるのは、同じ状態、または先の状態だけです（途中を飛ばしてもよい）。前の状態へは戻せません。
   * 流れは、①受講生IDとコースIDの両方で検索して、そのコースが本当にその受講生のものかを確認する（なければ404）
   * → ②今の状態から変更してよいかを確認する（前に戻すなら400）→ ③状態を更新する、の順です。
   * 検索と更新を1セットとして扱うため@Transactionalを付けています。
   * 処理の途中でエラーが発生した場合は、変更を取り消します。
   *
   * @param studentId  受講生ID
   * @param courseId   コースID（受講生コース情報のid）
   * @param nextStatus 変更後の申込状況
   * @return 変更後の申込状況
   * @throws StudentCourseNotFoundException そのコースが、指定した受講生のものとして見つからない場合
   * @throws InvalidStatusChangeException   前の状態へ戻そうとした場合
   */
  @Transactional
  public StudentCourseStatus updateStudentCourseStatus(Integer studentId, Integer courseId,
      ApplicationStatus nextStatus) {
    // ①受講生IDとコースIDの両方で検索する。別の受講生のコース・存在しないコースは、nullになる
    StudentCourseStatus studentCourseStatus =
        repository.searchStudentCourseStatus(studentId, courseId);
    if (studentCourseStatus == null) {
      throw new StudentCourseNotFoundException(
          "受講生ID " + studentId + " の受講生に、コースID " + courseId + " のコースは見つかりません。");
    }

    // ②今の状態から、指定された状態へ変更してよいかを確認する（ルールはApplicationStatusが持っている）
    ApplicationStatus currentStatus = studentCourseStatus.getStatus();
    if (!currentStatus.canChangeTo(nextStatus)) {
      throw new InvalidStatusChangeException(
          currentStatus.getLabel() + "から" + nextStatus.getLabel() + "へは変更できません。"
              + "申込状況は前の状態へ戻せません。");
    }

    // ③状態を変えて、データベースに反映する
    studentCourseStatus.setStatus(nextStatus);
    repository.updateStudentCourseStatus(studentCourseStatus);
    // ④変更後の申込状況を返す
    return studentCourseStatus;
  }
}
