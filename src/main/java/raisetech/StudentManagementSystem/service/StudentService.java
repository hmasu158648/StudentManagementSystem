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
import raisetech.StudentManagementSystem.domain.StudentSearchCondition;
import raisetech.StudentManagementSystem.exception.DuplicateStudentCourseException;
import raisetech.StudentManagementSystem.exception.InvalidStatusChangeException;
import raisetech.StudentManagementSystem.exception.StudentCourseNotFoundException;
import raisetech.StudentManagementSystem.exception.StudentNotFoundException;
import raisetech.StudentManagementSystem.repository.StudentRepository;

/**
 * 受講生に関する業務処理（検索・新規登録・更新・コースの追加・申込状況の変更・コースの削除）を担当するサービスクラスです。
 * コントローラーからの依頼を受け、リポジトリ（データベース操作）を組み合わせて処理します。
 */
@Service
@RequiredArgsConstructor
public class StudentService {

  private final StudentRepository repository;
  private final StudentConverter converter;

  /**
   * 条件に当てはまる受講生を検索し、受講生ごとのコース情報と申込状況をまとめた受講生詳細の一覧として返します。
   * 条件がすべて空なら全件を返します。
   * コース名や申込状況で絞り込んだ場合も、当てはまった受講生のすべてのコースと申込状況を返します。
   *
   * @param condition 検索条件
   * @return 条件に当てはまる受講生詳細の一覧
   */
  public List<StudentDetail> searchStudentList(StudentSearchCondition condition) {
    List<Student> studentList = repository.search(condition);
    // コースと申込状況は全件取得し、Converterが見つかった受講生の分だけを結びつける
    List<StudentCourse> studentsCourseList = repository.searchAllStudentCoursesList();
    List<StudentCourseStatus> studentCourseStatusList = repository.searchAllStudentCourseStatusList();
    return converter.convertStudentDetails(studentList, studentsCourseList, studentCourseStatusList);
  }

  /**
   * 受講生IDをもとに、受講生情報とその受講生に紐づくコース情報と申込状況を検索し、
   * 受講生詳細（StudentDetail）としてまとめて返します。
   * 論理削除済みの受講生も、一覧と同じく返します。
   *
   * @param id 検索対象の受講生ID
   * @return 受講生情報とコース情報と申込状況をまとめた受講生詳細
   * @throws StudentNotFoundException 指定したIDの受講生が存在しない場合
   */
  public StudentDetail searchStudent(Integer id) {
    Student student = repository.searchStudent(id);
    if (student == null) {
      throw new StudentNotFoundException("受講生ID " + id + " の受講生は見つかりません。");
    }
    List<StudentCourse> studentsCourseList = repository.searchStudentCourseList(student.getId());
    List<StudentCourseStatus> studentCourseStatusList = repository.searchStudentCourseStatusList(student.getId());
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
  public StudentDetail registerStudent(StudentDetail studentDetail) {
    Student student = studentDetail.getStudent();

    // レスポンスとデータベースを一致させる
    student.setIsDeleted(false);

    repository.registerStudent(student);

    List<StudentCourseStatus> studentCourseStatusList = new ArrayList<>();
    studentDetail.getStudentCourseList().forEach(studentCourse -> {
      initStudentCourse(studentCourse, student.getId());
      repository.registerStudentCourse(studentCourse);
      StudentCourseStatus studentCourseStatus = createInitialStatus(studentCourse.getId());
      repository.registerStudentCourseStatus(studentCourseStatus);
      studentCourseStatusList.add(studentCourseStatus);
    });

    studentDetail.setStudentCourseStatusList(studentCourseStatusList);
    return studentDetail;
  }

  /**
   * 登録済みの受講生に、コースを1つ追加します。申込状況は仮申込（TEMPORARY）で作ります。
   * 受講生の新規登録と同じく、受講生ID・開始日時（現在日時）・終了日時（1年後）はServiceがセットします
   * （リクエストで送られたコースID・受講生ID・日時は使いません）。
   * 受講生が存在しない、または論理削除済みの場合は、何も登録しません。
   * その受講生が、名前が完全に同じコースをすでに持っている場合も、何も登録しません。
   * 処理の途中でエラーが発生した場合は、すべての登録を取り消します。
   *
   * @param studentId     コースを追加する受講生のID
   * @param studentCourse 追加するコース情報（使うのはコース名だけ）
   * @return コース追加後の受講生詳細（受講生情報、すべてのコース、すべての申込状況）
   * @throws StudentNotFoundException        受講生が存在しない、または論理削除済みの場合
   * @throws DuplicateStudentCourseException 同じ名前のコースをすでに持っている場合
   */
  @Transactional
  public StudentDetail addStudentCourse(Integer studentId, StudentCourse studentCourse) {
    Student student = repository.searchStudent(studentId);
    // 削除した扱いの受講生にコースを足すのは不自然なので、見つからない場合と同じ扱いにする
    if (student == null || Boolean.TRUE.equals(student.getIsDeleted())) {
      throw new StudentNotFoundException("受講生ID " + studentId + " の受講生は見つかりません。");
    }

    // 名前が完全に同じコースだけを重複とみなす（「AWSコース」と「AWSフルコース」は別のコース）
    String courseName = studentCourse.getCourseName();
    boolean isDuplicate = repository.searchStudentCourseList(studentId).stream()
        .anyMatch(existing -> courseName.equals(existing.getCourseName()));
    if (isDuplicate) {
      throw new DuplicateStudentCourseException(
          "受講生ID " + studentId + " の受講生は、" + courseName + " をすでに受講しています。");
    }

    studentCourse.setId(null);
    initStudentCourse(studentCourse, studentId);
    repository.registerStudentCourse(studentCourse);
    repository.registerStudentCourseStatus(createInitialStatus(studentCourse.getId()));

    return new StudentDetail(student,
        repository.searchStudentCourseList(studentId),
        repository.searchStudentCourseStatusList(studentId));
  }

  /**
   * 新規登録するコース情報に、受講生idと開始日時・終了日時を初期値としてセットします。
   *
   * @param studentCourse 初期値をセットするコース情報
   * @param studentId     コースの持ち主である受講生（登録済みで、idが採番されている）
   */
  private void initStudentCourse(StudentCourse studentCourse, Integer studentId) {
    LocalDateTime now = LocalDateTime.now();

    studentCourse.setStudentId(studentId);
    studentCourse.setCourseStartAt(now);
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
    studentCourseStatus.setStatus(ApplicationStatus.TEMPORARY);
    return studentCourseStatus;
  }

  /**
   * １人の受講生情報と、その受講生に紐づくコース情報を更新します。
   * 処理の途中でエラーが発生した場合は、すべての更新を取り消します。
   * 受講生は削除フラグ（isDeleted）も含めて更新されるので、trueにすれば、データを消さずに「削除した扱い」にできます（論理削除）。
   * 削除フラグの指定がない（nullの）場合は、今の値を変えません。
   * コースは、コース名だけが更新されます（開始日時・終了日時は変わりません）。
   * 申込状況は、このメソッドでは更新されません（変更は updateStudentCourseStatus だけで行います）。
   * 更新の前に、受講生が存在することと、すべてのコースがその受講生のものであることを確認します。
   * 確認に失敗した場合は、何も更新しません。
   *
   * @param studentDetail 更新する受講生情報とコース情報
   * @throws StudentNotFoundException       指定した受講生が存在しない場合
   * @throws StudentCourseNotFoundException その受講生のものではないコースが含まれる場合
   */
  @Transactional
  public void updateStudent(StudentDetail studentDetail) {
    checkUpdateTarget(studentDetail);
    repository.updateStudent(studentDetail.getStudent());
    for (StudentCourse studentCourse : studentDetail.getStudentCourseList()) {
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
   * 流れは、1. 受講生IDとコースIDの両方で検索して、そのコースが本当にその受講生のものかを確認する（なければ404）
   * → 2. 今の状態から変更してよいかを確認する（前に戻すなら400）→ 3. 状態を更新する、の順です。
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
    StudentCourseStatus studentCourseStatus =
        repository.searchStudentCourseStatus(studentId, courseId);
    if (studentCourseStatus == null) {
      throw new StudentCourseNotFoundException(
          "受講生ID " + studentId + " の受講生に、コースID " + courseId + " のコースは見つかりません。");
    }

    ApplicationStatus currentStatus = studentCourseStatus.getStatus();
    if (!currentStatus.canChangeTo(nextStatus)) {
      throw new InvalidStatusChangeException(
          currentStatus.getLabel() + "から" + nextStatus.getLabel() + "へは変更できません。"
              + "申込状況は前の状態へ戻せません。");
    }

    studentCourseStatus.setStatus(nextStatus);
    repository.updateStudentCourseStatus(studentCourseStatus);
    return studentCourseStatus;
  }

  /**
   * 指定した受講生のコースを、申込状況といっしょに削除します。
   * コースと申込状況は1対1なので、片方だけが残らないように同じトランザクションで削除します。
   * 申込状況がコースを参照しているため、申込状況、コースの順に削除します。
   * 申込状況がどの状態でも削除できます。受講生は削除しません。
   *
   * @param studentId 受講生ID
   * @param courseId  コースID（受講生コース情報のid）
   * @throws StudentCourseNotFoundException そのコースが、指定した受講生のものとして見つからない場合
   */
  @Transactional
  public void deleteStudentCourse(Integer studentId, Integer courseId) {
    boolean isOwnCourse = repository.searchStudentCourseList(studentId).stream()
        .anyMatch(studentCourse -> studentCourse.getId().equals(courseId));
    if (!isOwnCourse) {
      throw new StudentCourseNotFoundException(
          "受講生ID " + studentId + " の受講生に、コースID " + courseId + " のコースは見つかりません。");
    }

    repository.deleteStudentCourseStatus(courseId);
    repository.deleteStudentCourse(courseId);
  }
}
