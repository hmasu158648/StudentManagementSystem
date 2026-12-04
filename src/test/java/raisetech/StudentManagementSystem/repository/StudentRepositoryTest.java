package raisetech.StudentManagementSystem.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import raisetech.StudentManagementSystem.data.ApplicationStatus;
import raisetech.StudentManagementSystem.data.Student;
import raisetech.StudentManagementSystem.data.StudentCourse;
import raisetech.StudentManagementSystem.data.StudentCourseStatus;

/**
 * StudentRepository（データベースとやり取りする係）のテストクラスです。
 *
 * <p>「データを探す」「登録する」「書き換える」といったデータベースの操作が、
 * 思いどおりに動くかをひとつずつ確かめます。
 * テスト用のデータベースを使うので、本物のデータは変わりません。
 * また、テストが終わるたびに変更は元にもどされるので、
 * 1つのテストでデータを増やしても、ほかのテストには影響しません。</p>
 */
// @MybatisTest：「MyBatis（SQLを実行する道具）とデータベースの部分だけを動かしてテストするよ」という目印。
// ControllerやServiceは読み込まれないので、Repositoryの動きだけを調べられる
@MybatisTest
class StudentRepositoryTest {

  // @Autowired：Spring（自動で部品を用意してくれる仕組み）が、StudentRepositoryを自動でここにセットしてくれる。
  // sut は「System Under Test（テストされる側）」の略で、これからテストする相手のこと
  @Autowired
  private StudentRepository sut;

  /**
   * 受講生を全員ぶん取り出せることを確かめるテストです。
   */
  @Test
  void 受講生の全件検索がおこなえること() {
    // 受講生を全員ぶん取り出す
    List<Student> actual = sut.search();
    // テスト用データに入っている受講生は16人。その人数と同じか確認する
    assertThat(actual.size()).isEqualTo(16);
  }

  /**
   * 受講生を「id（背番号のようなもの）」で1人だけ探せることを確かめるテストです。
   */
  @Test
  void 受講生をidで1人検索できること() {
    // idが1の受講生を探す
    Student actual = sut.searchStudent(1);

    // 見つかった人の名前が「山田太郎」か確認する
    assertThat(actual.getName()).isEqualTo("山田太郎");
  }

  /**
   * 受講生コース（どの人がどのコースを受けているかの記録）を全件取り出せることを確かめるテストです。
   */
  @Test
  void 受講生コースの全件検索がおこなえること() {
    // コースの記録を全部取り出す
    List<StudentCourse> actual = sut.searchAllStudentCoursesList();
    // テスト用データに入っているコースの記録は23件。その件数と同じか確認する
    assertThat(actual.size()).isEqualTo(23);
  }

  /**
   * 受講生idを指定して、その人が受けているコースだけを取り出せることを確かめるテストです。
   */
  @Test
  void 受講生IDに紐づく受講生コース情報を検索できること() {

    // 受講生idが1の人のコースだけを探す
    List<StudentCourse> actual = sut.searchStudentCourseList(1);

    // 山田太郎さんが受けているコースは3つ
    assertThat(actual.size()).isEqualTo(3);

    // コース名が3つとも合っているか確認する（順番は気にしない）
    assertThat(actual)
        .extracting(StudentCourse::getCourseName)
        .containsExactlyInAnyOrder("Javaコース", "AWSフルコース", "AIエンジニア育成コース");

    // 取り出したコースが、すべて受講生id=1の人のものか確認する（ほかの人のが混ざっていないか）
    assertThat(actual)
        .extracting(StudentCourse::getStudentId)
        .containsOnly(1);
  }

  /**
   * いない人のidで探したとき、エラーにならず「空っぽのリスト」が返ることを確かめるテストです。
   */
  @Test
  void 存在しない受講生IDでコースを検索すると空の一覧が返ること() {
    // 存在しない受講生id（999）でコースを探す
    List<StudentCourse> actual = sut.searchStudentCourseList(999);

    // 見つからなかったので、中身は空っぽのはず
    assertThat(actual).isEmpty();
  }

  /**
   * 新しい受講生を1人登録できることを確かめるテストです。
   */
  @Test
  void 受講生の登録がおこなえること() {
    // 登録する受講生を用意する（下の createValidStudent で作っている）
    Student student = createValidStudent();

    // データベースに登録する
    sut.registerStudent(student);

    // 登録後にもう一度全員を取り出す
    List<Student> actual = sut.search();

    // もとは16人だったので、1人増えて17人になっているはず
    assertThat(actual.size()).isEqualTo(17);
  }

  /**
   * 受講生の情報（ニックネームと地域）を書き換えて、保存できることを確かめるテストです。
   */
  @Test
  void 受講生の情報を更新できること() {
    // まず受講生id=1の人を取り出す
    Student student = sut.searchStudent(1);
    // ニックネームと地域を新しい内容に書き換える（この時点ではまだメモリ上だけの変更）
    student.setNickname("たろさん");
    student.setArea("兵庫県");

    // 書き換えた内容をデータベースに保存する
    sut.updateStudent(student);

    // 保存できたか確かめるため、もう一度データベースから取り出し直す
    Student actual = sut.searchStudent(1);

    // 新しいニックネームと地域になっているか確認する
    assertThat(actual.getNickname()).isEqualTo("たろさん");
    assertThat(actual.getArea()).isEqualTo("兵庫県");
  }

  /**
   * 受講生のコース名を書き換えて、保存できることを確かめるテストです。
   */
  @Test
  void 受講生のコース情報を更新できること() {
    // 受講生id=21の人のコース一覧を取り出し、その先頭の1つを選ぶ
    List<StudentCourse> studentCourseList = sut.searchStudentCourseList(21);
    StudentCourse studentCourse = studentCourseList.get(0);
    // コース名を新しい名前に書き換える
    studentCourse.setCourseName("Webマーケティングコース");

    // 書き換えた内容をデータベースに保存する
    sut.updateStudentCourse(studentCourse);

    // 保存できたか確かめるため、もう一度取り出し直す
    List<StudentCourse> actual = sut.searchStudentCourseList(21);

    // コース名が新しい名前になっているか確認する
    assertThat(actual.get(0).getCourseName()).isEqualTo("Webマーケティングコース");
  }

  /**
   * 受講生を「論理削除」できることを確かめるテストです。
   *
   * <p>論理削除とは、データそのものは消さずに「削除済み」という印だけをつける方法です。
   * 消してしまうと元にもどせませんが、印だけなら、あとで見直すこともできます。</p>
   */
  @Test
  void 特定の受講生を論理削除できること() {
    // 受講生id=1の人を取り出す
    Student student = sut.searchStudent(1);
    // 「削除済み」の印（isDeleted）をtrueにする
    student.setIsDeleted(true);

    // 印をつけた状態をデータベースに保存する
    sut.updateStudent(student);

    // 保存できたか確かめるため、もう一度取り出し直す
    Student actual = sut.searchStudent(1);

    // 「削除済み」の印がついているか確認する
    assertThat(actual.getIsDeleted()).isTrue();
  }

  /**
   * 受講生に新しいコースを追加できることを確かめるテストです。
   */
  @Test
  void 受講生のコースが登録されること() {
    // 追加するコースを用意する（コース名と、どの受講生のコースかだけを入れる）
    StudentCourse studentCourse = new StudentCourse();
    studentCourse.setCourseName("AIエンジニア育成コース");
    studentCourse.setStudentId(21);

    // データベースに登録する
    sut.registerStudentCourse(studentCourse);

    // 受講生id=21の人のコースを、もう一度取り出す
    List<StudentCourse> actual = sut.searchStudentCourseList(21);

    // もとからあった「Javaコース」と、追加した「AIエンジニア育成コース」の2つになっているか確認する
    assertThat(actual)
        .extracting(StudentCourse::getCourseName)
        .containsExactlyInAnyOrder("Javaコース", "AIエンジニア育成コース");

    // どのコースも受講生id=21の人のものか確認する
    assertThat(actual)
        .extracting(StudentCourse::getStudentId)
        .containsOnly(21);
  }

  /**
   * テスト用の「正しい受講生」を1人ぶん作って返します。
   *
   * <p>名前・ふりがな・メールアドレスなどを、ルールを守った形で入れておきます。
   * 登録のテストで、毎回同じ受講生を作る手間をはぶくための道具です。</p>
   *
   * @return 正しい内容が入った受講生（まだデータベースには登録されていない）
   */
  private Student createValidStudent() {
    // ①空の受講生を作る
    Student student = new Student();
    // ②名前・ふりがな（全角カタカナ）・メールアドレスを、ルールを守った正しい形で入れる
    student.setName("岡本太郎");
    student.setKanaName("オカモトタロウ");
    student.setNickname("オカモッチャン");
    student.setEmail("okamoto_taro@example.com");
    student.setArea("栃木県");
    student.setAge(63);
    student.setSex("男性");
    student.setRemark("");
    // 削除されていない状態（false）にしておく
    student.setIsDeleted(false);
    // ③できあがった受講生を、テストで使えるように返す
    return student;
  }

  /**
   * 申込状況（仮申込・本申込・受講中・受講終了など）を全件取り出せることを確かめるテストです。
   */
  @Test
  void 申込状況の全件検索が行えること() {
    // 申込状況を全部取り出す
    List<StudentCourseStatus> actual = sut.searchAllStudentCourseStatusList();

    // コースの記録が23件あり、1つのコースに申込状況は1つなので、23件になるはず
    assertThat(actual).hasSize(23);
  }

  /**
   * 受講生idを指定して、その人のコースの申込状況を取り出せることを確かめるテストです。
   */
  @Test
  void 受講生IDに紐づく申込状況の検索が行えること() {
    // 受講生id=1の人の申込状況を探す
    List<StudentCourseStatus> actual = sut.searchStudentCourseStatusList(1);

    // 【この確認の流れ】
    // ① assertThat(actual)：「取り出した申込状況のリスト」を、これから調べる対象にする
    // ② extracting(...)：リストの中身から、見たい項目だけを抜き出す。
    //    ここでは「コースID」と「申込状況」の2つを、ペア（tuple＝2つ以上をひとまとめにしたもの）にする。
    //    たとえば「コース1 と 受講終了」で1ペア。
    //    ペアにすると「どのコースが、どの状態か」の組み合わせまで正しいか確かめられる
    // ③ containsExactlyInAnyOrder(...)：「下の3ペアだけが、過不足なく入っているか」を確認する。
    //    InAnyOrder なので、並んでいる順番は気にしない（足りなくても、余分があってもNG）
    assertThat(actual)
        .extracting(StudentCourseStatus::getStudentCourseId, StudentCourseStatus::getStatus)
        .containsExactlyInAnyOrder(
            // コース1 は「受講終了」
            tuple(1, ApplicationStatus.COMPLETED),
            // コース2 は「受講中」
            tuple(2, ApplicationStatus.IN_PROGRESS),
            // コース3 は「本申込」
            tuple(3, ApplicationStatus.CONFIRMED));
  }

  /**
   * いない人のidで探したとき、エラーにならず「空っぽのリスト」が返ることを確かめるテストです。
   */
  @Test
  void 存在しない受講生IDで申込状況を検索すると空のリストが返ること() {
    // 存在しない受講生id（999）で申込状況を探す
    List<StudentCourseStatus> actual = sut.searchStudentCourseStatusList(999);

    // 見つからなかったので、中身は空っぽのはず
    assertThat(actual).isEmpty();
  }

  /**
   * 新しい申込状況を登録できることを確かめるテストです。
   */
  @Test
  void 申込状況の登録が行えること() {
    // 準備：申込状況をまだ持っていない新しいコースを登録する（受講生id=2 はAWSフルコースを持っていない）
    StudentCourse studentCourse = new StudentCourse();
    studentCourse.setStudentId(2);
    studentCourse.setCourseName("AWSフルコース");
    sut.registerStudentCourse(studentCourse);

    // 今登録したコースに対する申込状況を用意する（状態は「仮申込」）
    StudentCourseStatus studentCourseStatus = new StudentCourseStatus();
    studentCourseStatus.setStudentCourseId(studentCourse.getId());
    studentCourseStatus.setStatus(ApplicationStatus.TEMPORARY);

    // データベースに登録する
    sut.registerStudentCourseStatus(studentCourseStatus);

    // 自動採番されたidが反映されていること（RESTART WITH 124 の続きから採番される）
    assertThat(studentCourseStatus.getId()).isEqualTo(124);
    // 登録した申込状況が、受講生id=2 の申込状況として取得できること
    // （受講生id=2の申込状況を探し、「コースID と 申込状況」のペアを取り出して、
    //   今登録した「新しいコースと仮申込」のペアが入っているか確認する。
    //   contains は「入っていればOK」なので、もとからある他のペアがあっても問題ない）
    assertThat(sut.searchStudentCourseStatusList(2))
        .extracting(StudentCourseStatus::getStudentCourseId, StudentCourseStatus::getStatus)
        .contains(tuple(studentCourse.getId(), ApplicationStatus.TEMPORARY));
  }

  /**
   * 同じコースに申込状況を2つ登録しようとすると、エラーになることを確かめるテストです。
   *
   * <p>コースと申込状況は「1対1」と決まっているので、2つ目はデータベースが断ります。</p>
   */
  @Test
  void 同じコースに申込状況を2つ登録しようとするとエラーになること() {
    // コースid=1 には、すでに申込状況（id=101）が登録されている
    StudentCourseStatus studentCourseStatus = new StudentCourseStatus();
    studentCourseStatus.setStudentCourseId(1);
    studentCourseStatus.setStatus(ApplicationStatus.TEMPORARY);

    // UNIQUE制約（同じ値を2回入れてはいけないというルール）に違反するため、例外が発生すること（コースと申込状況は1:1）
    assertThatThrownBy(() -> sut.registerStudentCourseStatus(studentCourseStatus))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  /**
   * 受講生idとコースidの2つを指定して、ぴったり1件の申込状況を取り出せることを確かめるテストです。
   */
  @Test
  void 受講生IDとコースIDを指定して申込状況を検索できること() {
    // 受講生id=1のコース1は、data.sqlで「受講終了」にしている
    StudentCourseStatus actual = sut.searchStudentCourseStatus(1, 1);

    // コースidと申込状況が、用意したデータどおりか確認する
    assertThat(actual.getStudentCourseId()).isEqualTo(1);
    assertThat(actual.getStatus()).isEqualTo(ApplicationStatus.COMPLETED);
  }

  /**
   * 受講生とコースの組み合わせがまちがっているとき、見つからず null が返ることを確かめるテストです。
   */
  @Test
  void 別の受講生のコースを指定して申込状況を検索するとnullが返ること() {
    // コース4は、受講生id=1のコース（1・2・3）ではないので、持ち主ちがいで見つからない
    StudentCourseStatus actual = sut.searchStudentCourseStatus(1, 4);

    // 見つからないときは null（何もない）が返る
    assertThat(actual).isNull();
  }

  /**
   * 存在しないコースidで探したとき、見つからず null が返ることを確かめるテストです。
   */
  @Test
  void 存在しないコースIDで申込状況を検索するとnullが返ること() {
    // 存在しないコースid（999）で探す
    StudentCourseStatus actual = sut.searchStudentCourseStatus(1, 999);

    // 見つからないときは null（何もない）が返る
    assertThat(actual).isNull();
  }

  /**
   * 申込状況を書き換えて保存できること、そして関係ない申込状況は変わらないことを確かめるテストです。
   */
  @Test
  void 申込状況を更新できること() {
    // 取得 → 変更 → 更新 → 取り直して確認。受講生id=1のコース3は「本申込」
    StudentCourseStatus studentCourseStatus = sut.searchStudentCourseStatus(1, 3);
    // 状態を「受講中」に書き換える
    studentCourseStatus.setStatus(ApplicationStatus.IN_PROGRESS);

    // 書き換えた内容をデータベースに保存する
    sut.updateStudentCourseStatus(studentCourseStatus);

    // 保存できたか確かめるため、もう一度取り出し直す
    StudentCourseStatus actual = sut.searchStudentCourseStatus(1, 3);
    assertThat(actual.getStatus()).isEqualTo(ApplicationStatus.IN_PROGRESS);
    // 状態だけが変わり、どのコースの申込状況かは変わっていないこと
    assertThat(actual.getStudentCourseId()).isEqualTo(3);
    // 他のコース（コース1は「受講終了」）が巻き込まれていないこと（WHEREが1行だけに効いている確認）
    assertThat(sut.searchStudentCourseStatus(1, 1).getStatus())
        .isEqualTo(ApplicationStatus.COMPLETED);
  }
}
