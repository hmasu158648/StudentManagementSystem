package raisetech.StudentManagementSystem.controller.converter;

// 【importとは】他のファイルにある部品を、このファイルで使えるようにする「お取り寄せ」の宣言
// assertThat：検証用の道具（AssertJ）。static importなので、頭に名前を付けず assertThat(...) と書ける
import static org.assertj.core.api.Assertions.assertThat;

// List：データを順番に並べて入れておく入れ物（リスト）
import java.util.List;
// @BeforeEach：各テストの前に実行するメソッドの目印（JUnit＝テストを動かす道具）
import org.junit.jupiter.api.BeforeEach;
// @Test：テストのメソッドの目印
import org.junit.jupiter.api.Test;
// ApplicationStatus：申込状況（仮申込・本申込・受講中・受講終了）
import raisetech.StudentManagementSystem.data.ApplicationStatus;
// Student：受講生1人分の情報
import raisetech.StudentManagementSystem.data.Student;
// StudentCourse：受講生が受けているコース1つ分の情報
import raisetech.StudentManagementSystem.data.StudentCourse;
// StudentCourseStatus：コース1つ分の申込状況
import raisetech.StudentManagementSystem.data.StudentCourseStatus;
// StudentDetail：受講生・コース・申込状況を1セットにしたもの
import raisetech.StudentManagementSystem.domain.StudentDetail;

/**
 * StudentConverter（受講生とコース情報を、受講生詳細にまとめる係）のテストクラスです。
 * Springやデータベースは使わず、StudentConverterを直接 new して動きを確かめます。
 *
 * <p>【テストって何？】
 * 「このメソッドは、こういう入力のとき、こういう結果になるはず」という予想を、プログラムで自動チェックするものです。
 * テストは、次の3つの手順で書くとわかりやすくなります。
 * <ol>
 *   <li>【事前準備】テストに使うデータを用意する</li>
 *   <li>【実行】テストしたいメソッドを呼ぶ</li>
 *   <li>【検証】結果が予想どおりか確認する</li>
 * </ol>
 */
class StudentConverterTest {

  // sut：System Under Test（テストの対象）の略。ここではテストしたいStudentConverterのこと
  private StudentConverter sut;

  /**
   * 各テストが始まる前に毎回呼ばれ、テスト対象のStudentConverterを新しく作ります。
   * テストごとに作り直すので、前のテストの影響を受けません。
   */
  // @BeforeEach：「それぞれの@Testの前に、毎回このメソッドを実行してね」という目印
  @BeforeEach
  void before() {
    // new：StudentConverterの新品を1つ作って、sutに入れる（毎回まっさらな状態でテストを始めるため）
    sut = new StudentConverter();
  }

  /**
   * 受講生1人と、その人のコース1つを渡したとき、
   * 受講生とコースがセットになった受講生詳細が1件作られることを確かめます。
   */
  // @Test：「このメソッドはテストだよ」という目印
  @Test
  void 受講生一覧とコース情報から_受講生ごとの詳細情報を作成できること() {
    // 【事前準備】受講生を1人と、その人のコースを１つ用意する
    // 受講生のid（番号）として使う数字を、idという名前の入れ物に入れておく（999に深い意味はなく、テスト用の適当な番号）
    Integer id = 999;
    // 受講生を新しく作る
    Student student = new Student();
    // 作った受講生に、idを入れる（setId＝idの値をセットする）
    student.setId(id);

    // コースの持ち主として、同じid（999）を studentId にセットする
    // コースを新しく作る
    StudentCourse studentCourse = new StudentCourse();
    // 「このコースは999番の人のもの」と分かるように、持ち主のidを入れる
    studentCourse.setStudentId(id);

    //【実行】受講生の一覧とコースの一覧を渡して、受講生詳細の一覧を作ってもらう
    // （3つ目の List.of() は「申込状況は1件もない」という意味。このテストでは申込状況は調べない）
    List<StudentDetail> actual = sut.convertStudentDetails(List.of(student), List.of(studentCourse), List.of());

    // 【検証】assertThat(調べたい値)に続けて「こうなっているはず」を書く。違っていたらテストは失敗する
    // 受講生詳細が1件だけできている（hasSize(1)：要素数が1）
    assertThat(actual).hasSize(1);
    // 入れた受講生が、そのまま入っている（isEqualTo：同じ内容かどうか）
    assertThat(actual.get(0).getStudent()).isEqualTo(student);
    // コースの一覧に、用意したコースだけが入っている（containsExactly：ちょうどこの要素だけ）
    assertThat(actual.get(0).getStudentCourseList()).containsExactly(studentCourse);
  }

  /**
   * 他の受講生のコースが混ざっていても、
   * 受講生のidとコースの受講生idが一致するコースだけが割り当てられることを確かめます。
   */
  @Test
  void 受講生一覧とコース情報から_受講生IDが一致するコースだけが割り当てられること() {
    // 【事前準備】受講生１人と、その人のコース・別のコースを１つずつ用意する
    // この受講生のid（999）
    Integer id = 999;
    Integer otherId = 111; // 別の受講生のid

    // 受講生を作って、idを入れる（この人は999番）
    Student student = new Student();
    student.setId(id);

    // この受講生（999）のコース
    // コースを作って、持ち主のidに999を入れる
    StudentCourse studentCourse = new StudentCourse();
    studentCourse.setStudentId(id);

    // 別の受講生（111）のコース。999の人には割り当てられないはず
    // コースを作って、持ち主のidに111を入れる
    StudentCourse otherStudentCourse = new StudentCourse();
    otherStudentCourse.setStudentId(otherId);

    //【実行】2つのコースを両方渡して、振り分けてもらう
    // 受講生は999の1人だけ、コースは「111のコース」と「999のコース」の2つを、混ぜて渡す
    // （申込状況は調べないので、3つ目は空のリスト）
    List<StudentDetail> actual = sut.convertStudentDetails(List.of(student), List.of(otherStudentCourse, studentCourse), List.of());

    //【検証】
    // 受講生は1人だけなので、受講生詳細も1件
    assertThat(actual).hasSize(1);
    // できた受講生詳細の1件目（get(0)＝0番目＝最初の1件）に、入れた受講生が入っている
    assertThat(actual.get(0).getStudent()).isEqualTo(student);
    // 別の受講生のコース（otherStudentCourse）は入らず、自分のコースだけが入っている
    assertThat(actual.get(0).getStudentCourseList()).containsExactly(studentCourse);
  }

  /**
   * 申込状況が、その受講生のコースに紐づくものだけ割り当てられることを確かめます。
   * 受講生2人・コース2つ・申込状況2つを、わざとまぜて渡します。
   */
  @Test
  void 受講生一覧とコースと申込状況から_受講生のコースに紐づく申込状況だけが割り当てられること() {
    // 【事前準備】受講生999と111、それぞれのコース（id=1・2）、それぞれの申込状況を用意する
    // 受講生を新しく作る（new）。idは「999番の人」にする（setId＝idの値を入れる）
    Student student = new Student();
    student.setId(999);
    // もう1人、別の受講生を作る。idは「111番の人」
    Student otherStudent = new Student();
    otherStudent.setId(111);

    // 999番の人のコースを作る。コース自身のidは1
    StudentCourse studentCourse = new StudentCourse();
    studentCourse.setId(1);
    // このコースの持ち主は999番（studentId＝持ち主の受講生id）
    studentCourse.setStudentId(999);

    // 111番の人のコースを作る。コース自身のidは2
    StudentCourse otherStudentCourse = new StudentCourse();
    otherStudentCourse.setId(2);
    // このコースの持ち主は111番
    otherStudentCourse.setStudentId(111);

    // ここまでで、コースの持ち主が次のように決まった（まとめ）
    //   ・受講生999（student）    は、コース1（studentCourse）を持っている
    //   ・受講生111（otherStudent）は、コース2（otherStudentCourse）を持っている

    // コース1の申込状況を作る。studentCourseId＝「どのコースの申込状況か」なので1
    StudentCourseStatus studentCourseStatus = new StudentCourseStatus();
    studentCourseStatus.setStudentCourseId(1);
    // 状態は「本申込（CONFIRMED）」にする
    studentCourseStatus.setStatus(ApplicationStatus.CONFIRMED);

    // コース2の申込状況を作る。studentCourseIdは2
    StudentCourseStatus otherStudentCourseStatus = new StudentCourseStatus();
    otherStudentCourseStatus.setStudentCourseId(2);
    // 状態は「受講終了（COMPLETED）」にする（1つ目と違う状態にして、取り違えたらすぐ分かるようにしている）
    otherStudentCourseStatus.setStatus(ApplicationStatus.COMPLETED);

    // ここまでで、準備が完了。次のような関係になっている（まとめ）
    //   ・受講生999 → コース1 → 申込状況は「本申込（CONFIRMED）」
    //   ・受講生111 → コース2 → 申込状況は「受講終了（COMPLETED）」
    // 下の【検証】では、この関係どおりに振り分けられたかを確かめる


    // 【実行】コースも申込状況も、順番をわざと入れ替えて渡す
    // （順番がバラバラでも、idを手がかりに正しく振り分けられるかを試すため）
    List<StudentDetail> actual = sut.convertStudentDetails(
        // 受講生の一覧：999番、111番の順
        List.of(student, otherStudent),
        // コースの一覧：111番のコース、999番のコースの順（わざと逆）
        List.of(otherStudentCourse, studentCourse),
        // 申込状況の一覧：コース2の分、コース1の分の順（わざと逆）
        List.of(otherStudentCourseStatus, studentCourseStatus));

    // 【検証】受講生ごとに、自分のコースの申込状況だけが入っている
    // 受講生が2人なので、受講生詳細も2件できている
    assertThat(actual).hasSize(2);
    // 1件目（999番の人）には、コース1の申込状況だけが入っている
    assertThat(actual.get(0).getStudentCourseStatusList()).containsExactly(studentCourseStatus);
    // 2件目（111番の人）には、コース2の申込状況だけが入っている
    assertThat(actual.get(1).getStudentCourseStatusList()).containsExactly(otherStudentCourseStatus);
  }

  /**
   * 受講生が複数のコースを持つとき、すべてのコースの申込状況が割り当てられることを確かめます。
   */
  @Test
  void 受講生が複数のコースを持つ場合_すべてのコースの申込状況が割り当てられること() {
    // 【事前準備】受講生999を1人と、その人のコース2つ（id=1・2）を用意する
    // 受講生を作り、idを999にする
    Student student = new Student();
    student.setId(999);

    // どちらのコースも、持ち主は同じ受講生999
    // コース1を作る（コース自身のidは1、持ち主は999番）
    StudentCourse course1 = new StudentCourse();
    course1.setId(1);
    course1.setStudentId(999);
    // コース2を作る（コース自身のidは2、持ち主はコース1と同じ999番）
    StudentCourse course2 = new StudentCourse();
    course2.setId(2);
    course2.setStudentId(999);

    // コースごとに1つずつ、申込状況を用意する（studentCourseId＝どのコースの申込状況か）
    // コース1の申込状況：状態は「仮申込（TEMPORARY）」
    StudentCourseStatus status1 = new StudentCourseStatus();
    status1.setStudentCourseId(1);
    status1.setStatus(ApplicationStatus.TEMPORARY);
    // コース2の申込状況：状態は「受講中（IN_PROGRESS）」
    StudentCourseStatus status2 = new StudentCourseStatus();
    status2.setStudentCourseId(2);
    status2.setStatus(ApplicationStatus.IN_PROGRESS);

    // 【実行】受講生1人・コース2つ・申込状況2つを渡して、受講生詳細を作ってもらう
    // （List.of(...)：渡したものを順に並べた、変更できないリストを作る）
    List<StudentDetail> actual = sut.convertStudentDetails(
        List.of(student), List.of(course1, course2), List.of(status1, status2));

    // 【検証】受講生詳細は1件で、その中に2つのコース分の申込状況が両方入っている
    // 受講生は1人だけなので、受講生詳細も1件
    assertThat(actual).hasSize(1);
    // containsExactlyInAnyOrder：順番は問わず、ちょうどこの要素だけが入っている
    assertThat(actual.get(0).getStudentCourseStatusList())
        .containsExactlyInAnyOrder(status1, status2);
  }
}
