package raisetech.StudentManagementSystem.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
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
 * StudentService（業務処理）の単体テストです。
 * 本物のDBは使わず、Mockito（モック＝偽物の部品）でRepositoryとConverterを置き換えて、
 * 「Serviceが必要な部品を正しく呼び出しているか」を確認します。
 * <p>
 * 【たとえ話】Serviceは「作業をする人」、Repositoryは「倉庫（DB）の係」、Converterは「情報を整理する係」です。
 * 作業をする人が、必要な係に正しくお願いできているかを調べます。
 * 本物の倉庫は使わず、ものまね役（偽物）の係にお願いするので、DBがなくてもテストできます。
 *
 * <p>【用語】
 * <ul>
 *   <li>単体テスト：プログラムの小さな部分（ここではService）だけを取り出して、正しく動くか調べるテスト</li>
 *   <li>正常系：入力も流れも正しい、うまくいく場合のテスト</li>
 *   <li>異常系：エラーが起きる、うまくいかない場合のテスト</li>
 * </ul>
 *
 * <p>【各テストの書き方の流れ】事前準備（材料をそろえる）→ 実行（テストしたい処理を動かす）→ 検証（結果が正しいか確かめる）
 */
// @ExtendWith(MockitoExtension.class)：「ものまね役（@Mock）をこのテストで使うよ」という目印
@ExtendWith(MockitoExtension.class)
class StudentServiceTest {

  // ==================== ① repository（ものまね役の倉庫係） ====================

  /**
   * ものまね役（偽物）の「倉庫係」です。
   * 本物の倉庫（DB）にはつながりません。そのかわり「何回お願いされたか」をメモしてくれるので、
   * テストの最後に「ちゃんと頼まれたか」を確かめられます。
   *
   * <p>【なぜ @MockitoBean ではなく @Mock なのか】
   * このテストでは、作業をする人（Service）を自分で new して、偽物の係を自分の手で渡しています。
   * 自分で渡せるので、Spring の道具箱は不要です。偽物を作るだけの @Mock で足ります。
   * （Spring に渡してもらうテスト、たとえば StudentControllerTest では @MockitoBean を使います）
   */
  // @Mock：本物ではなく、偽物のRepositoryを作る目印
  @Mock
  private StudentRepository repository;

  // ==================== ② converter（ものまね役の整理係） ====================

  /**
   * ものまね役（偽物）の「整理係」です。
   * 受講生の名簿とコースの名簿を1つにまとめる係ですが、このテストでは本物は使わず、
   * 「ちゃんと頼まれたか」だけを確かめます。
   */
  @Mock
  private StudentConverter converter;

  // ==================== ③ sut（テストされる対象のService） ====================

  /**
   * 今回テストされる本人（本物のStudentService）です。「作業をする人」にあたります。
   * sut（サット）は System Under Test（＝テストされる対象）の略で、テストの世界でよく使う名前です。
   * 各テストが始まる前に、偽物の係を持たせた新しいものが作られます。
   */
  private StudentService sut;

  // @BeforeEach：「各テストが始まる前に、毎回これを実行してね」という目印（テスト前の準備係）
  @BeforeEach
  void before() {
    // 偽物のRepositoryとConverterを渡して、テストしたいServiceを新しく作る。
    // テストのたびに作り直すので、前のテストの影響を受けない
    sut = new StudentService(repository, converter);
  }

  // ==================== 【正常系】うまくいく場合のテスト ====================

  /**
   * 【正常系】受講生の一覧を調べる機能（searchStudentList）のテストです。
   * たとえるなら「全員の名簿をください」と言われた作業役（Service）が、
   * ①倉庫係（Repository）に「受講生の名簿」と「コースの名簿」をそれぞれ1回ずつ頼み、
   * ②もらった2つの名簿を整理係（Converter）に渡して1つにまとめてもらえているか、を確かめます。
   */
  // @Test：「これはテストだよ」という目印（JUnitが自動で実行する）。
  // テスト名は日本語で「何をテストして、どうなればOKか」を表している
  @Test
  void 受講生詳細の一覧検索_リポジトリとコンバーターの処理が適切に呼び出せていること() {
    // 【事前準備】偽物のRepositoryが「返事」として返すリスト（今回は空っぽ）を用意する
    List<Student> studentList = new ArrayList<>();
    List<StudentCourse> studentCourseList = new ArrayList<>();
    List<StudentCourseStatus> studentCourseStatusList = new ArrayList<>();
    // when(...).thenReturn(...)：「このメソッドが呼ばれたら、このリストを返してね」という約束。
    // 偽物は約束した返事しかできないので、先に決めておく
    when(repository.search()).thenReturn(studentList);
    when(repository.searchAllStudentCoursesList()).thenReturn(studentCourseList);
    when(repository.searchAllStudentCourseStatusList()).thenReturn(studentCourseStatusList);

    // 【実行】テストしたいメソッドを呼ぶ（戻り値の中身は、このテストでは調べない）
    // 下の1行は、戻り値を受け取る場合の書き方の例（今は使わないのでコメントにしてある）
    // List<StudentDetail> actual = sut.searchStudentList();
    sut.searchStudentList();

    // 【検証】作業をする人（Service）が、各係に正しくお願いしたかを確認する
    // 下の1行は、値を比べる場合の書き方の例（今は使わないのでコメントにしてある）
    // Assertions.assertEquals(expected, actual);
    // （verify(偽物, times(回数)).メソッド()：「偽物のそのメソッドが、指定した回数だけ呼ばれたか」を確かめる書き方）
    // ①Repositoryへの「受講生を全件ください」が、ちょうど1回呼ばれたこと（times(1)＝1回）
    verify(repository, times(1)).search();
    // ②Repositoryへの「コースを全件ください」が、ちょうど1回呼ばれたこと
    verify(repository, times(1)).searchAllStudentCoursesList();
    // ③Repositoryへの「申込状況を全件ください」が、ちょうど1回呼ばれたこと
    verify(repository, times(1)).searchAllStudentCourseStatusList();
    // ④Converterが、①〜③でもらった3つのリストを受け取って、ちょうど1回呼ばれたこと
    verify(converter, times(1))
        .convertStudentDetails(studentList, studentCourseList, studentCourseStatusList);
  }

  /**
   * 【正常系】受講生を1人だけ調べる機能（searchStudent）のテストです。
   * 番号（ID）を伝えると、作業役（Service）が倉庫係（Repository）に
   * 「この番号の受講生」と「その人のコース」を探してもらい、
   * 2つを1セット（StudentDetail）にして返せているか、を確かめます。
   */
  @Test
  void 受講生詳細の検索_リポジトリの処理が適切に呼び出せていること() {
    // 【事前準備】テスト用のID（999番）と、その番号の受講生を用意する
    Integer id = 999;
    // ①テスト用の受講生を作り、番号（ID）をつける
    //   （Serviceの中で student.getId() を使うので、IDが入っていないと困る）
    Student student = new Student();
    student.setId(id);
    // ②コース一覧は空っぽのリストにしておく（このテストでは中身は大事ではない）
    List<StudentCourse> studentCourseList = new ArrayList<>();
    List<StudentCourseStatus> studentCourseStatusList = new ArrayList<>();
    when(repository.searchStudentCourseStatusList(id)).thenReturn(studentCourseStatusList);
    // ③偽物のRepositoryに「999番の受講生を探されたら、①の受講生を返してね」と約束させる
    when(repository.searchStudent(id)).thenReturn(student);
    // ④同じく「999番のコースを探されたら、②のコース一覧を返してね」と約束させる
    when(repository.searchStudentCourseList(id)).thenReturn(studentCourseList);

    // 【実行】テストしたいメソッドを呼んで、戻り値（actual＝実際の結果）を受け取る
    StudentDetail actual = sut.searchStudent(id);

    // 【検証】
    // ①受講生の検索が、999番で1回呼ばれたこと
    verify(repository, times(1)).searchStudent(id);
    // ②コースの検索が、受講生の番号999で1回呼ばれたこと
    verify(repository, times(1)).searchStudentCourseList(id);
    verify(repository, times(1)).searchStudentCourseStatusList(id);
    // ③戻り値に、Repositoryからもらった受講生とコース一覧が入っていること
    //   （assertEquals(期待する値, 実際の値)：同じなら合格、ちがえば失敗）
    assertEquals(student, actual.getStudent());
    assertEquals(studentCourseList, actual.getStudentCourseList());
    assertEquals(studentCourseStatusList, actual.getStudentCourseStatusList());
  }

  /**
   * 【正常系】新しい受講生を登録する機能（registerStudent）のテストです。
   * 次の4つができているかを確かめます。
   * ①受講生とコースを、倉庫係（Repository）に1回ずつしまってもらった
   * ②「削除済み」の印が、「削除されていない」に自動で直った
   * ③コースに、受講生の番号が自動で書きこまれた
   * ④コースの開始日は「今」、終了日は「ちょうど1年後」に自動で決まった
   */
  @Test
  void 受講生詳細の登録_受講生とコースが登録され_コースに受講生IDと開始日時と終了日時が設定されること() {
    // 【事前準備】
    // 999番の受講生を用意する（本物ならDBが自動でつける番号を、先に自分でセットしておく）
    Student student = new Student();
    student.setId(999);
    // 削除フラグ（「削除済み」の印）を、わざと true（削除済み）にしておく。
    // 登録のあとに false（未削除）へ書きかわるかを確かめるため
    student.setIsDeleted(true);
    StudentCourse studentCourse = new StudentCourse();
    studentCourse.setId(201);
    // 受講生とコース（1件）を1セットにして、登録する受講生詳細にする
    StudentDetail studentDetail = new StudentDetail(student, List.of(studentCourse), new ArrayList<>());

    // 【実行】登録の直前と直後の時刻をメモしておく（開始日時が「登録した時刻」かを、あとで調べるため）
    LocalDateTime before = LocalDateTime.now();
    sut.registerStudent(studentDetail);
    LocalDateTime after = LocalDateTime.now();

    // 【検証】①受講生とコースの登録が、それぞれ1回ずつ呼ばれたこと
    verify(repository, times(1)).registerStudent(student);
    verify(repository, times(1)).registerStudentCourse(studentCourse);
    verify(repository, times(1)).registerStudentCourseStatus(any(StudentCourseStatus.class));
    // ②削除フラグが false（未削除）に書きかわっていること
    // （assertFalse：「中身が false なら合格」／ assertTrue：「中身が true なら合格」）
    assertFalse(student.getIsDeleted());
    // ③コースに、受講生の番号（999）がセットされていること
    assertEquals(999, studentCourse.getStudentId());
    // ④開始日時が、実行の直前〜直後の間に入っていること（＝登録した時刻になっている）
    //   （isBefore＝より前、isAfter＝より後。「前でも後でもない」＝その間）
    LocalDateTime startAt = studentCourse.getCourseStartAt();
    assertTrue(!startAt.isBefore(before) && !startAt.isAfter(after));
    // ⑤終了日時が、開始日時のちょうど1年後であること（plusYears(1)＝1年足す）
    assertEquals(startAt.plusYears(1), studentCourse.getCourseEndAt());
  }

  /**
   * 【正常系】受講生の情報を書きかえる機能（updateStudent）のテストです。
   * 作業役（Service）が、倉庫係（Repository）に
   * 「受講生の情報を書きかえてね」「コースの情報も書きかえてね」と、1回ずつ頼めているかを確かめます。
   */
  @Test
  void 受講生詳細の更新_リポジトリの処理が適切に呼び出せていること() {
    // 【事前準備】受講生1人とコース1件を持つ受講生詳細を作る
    // ①テスト用の受講生を作る（番号以外の中身は、このテストでは大事ではないので空のまま）
    Student student = new Student();
    student.setId(999);
    // ②テスト用のコースを1件作る
    StudentCourse studentCourse = new StudentCourse();
    studentCourse.setId(201);
    // ③受講生とコース一覧（1件だけのリスト）を1セットにして、更新する受講生詳細にする
    StudentDetail studentDetail = new StudentDetail(student, List.of(studentCourse), new ArrayList<>());
    // ④受講生が存在し、コースがその受講生のものであることにする
    when(repository.searchStudent(999)).thenReturn(student);
    when(repository.searchStudentCourseList(999)).thenReturn(List.of(studentCourse));

    // 【実行】テストしたいメソッド（受講生詳細の更新）を呼ぶ
    // （Repositoryは偽物なので、本物のDBは何も変わらない）
    sut.updateStudent(studentDetail);

    // 【検証】
    // ①受講生の更新が、この受講生で1回呼ばれたこと
    verify(repository, times(1)).updateStudent(student);
    // ②コースの更新が、このコースで1回呼ばれたこと（コースは1件なので1回だけ）
    verify(repository, times(1)).updateStudentCourse(studentCourse);
    verify(repository, never()).updateStudentCourseStatus(any());
  }

  // ==================== 【異常系】うまくいかない場合のテスト ====================

  /**
   * 【異常系】受講生の一覧を調べている途中で、倉庫（DB）に問題が起きた場合のテストです。
   * 最初の「受講生の名簿をください」の時点で失敗したら、
   * ①「問題が起きたよ！」という知らせ（例外）が、そのまま外へ伝わる
   * ②そのあとの作業（コースの名簿をもらう・整理する）には進まない
   * の2つを確かめます。（失敗したのに作業を続けてしまうと困るからです）
   */
  @Test
  void 受講生詳細の一覧検索_受講生の全件取得で例外が発生した場合_例外が投げられ後続の処理は呼ばれないこと() {
    // 【事前準備】受講生の全件取得で、DBエラーが起きたことにする
    // （thenThrow：「このメソッドが呼ばれたら、値を返す代わりに、エラーを出してね」という約束）
    when(repository.search()).thenThrow(new RuntimeException("DBエラー"));

    // 【実行・検証】①エラーがそのまま呼び出し元に投げられること
    // （assertThrows：→の右側（ラムダ式＝「この処理をやってね」という短い書き方）を実行して、
    //  指定した種類のエラーが出れば合格）
    assertThrows(RuntimeException.class, () -> sut.searchStudentList());
    // ②途中で止まるため、コース取得とConverterは呼ばれていないこと
    // （never()：1回も呼ばれていない。any()：どんな引数でもOK、という意味）
    verify(repository, never()).searchAllStudentCoursesList();
    verify(repository, never()).searchAllStudentCourseStatusList();
    verify(converter, never()).convertStudentDetails(any(), any(), any());
  }

  /**
   * 【異常系】いない人の番号（ID）で調べた場合のテストです。
   * 見つからないと、倉庫係（Repository）は「何も入っていない」（null）を返します。
   * 今のプログラムは、その「空っぽ」の人の番号を使おうとして、
   * NullPointerException（ヌルポ＝空っぽのものを使おうとしたエラー）になります。
   * このエラーが起きること、そしてコースを探す作業には進まないことを確かめます。
   * （将来「見つかりません」という専用のエラーを作ったら、このテストも書きかえます）
   */
  @Test
  void 受講生詳細の検索_存在しないIDの場合_NullPointerExceptionが発生しコース検索は呼ばれないこと() {
    // 【事前準備】存在しない番号なので、偽物のRepositoryが null（見つからなかった）を返すことにする
    Integer id = 999;
    when(repository.searchStudent(id)).thenReturn(null);

    // 【実行・検証】①今のプログラムでは NullPointerException が出ること
    //   （あとでエラー処理を追加したら、ここで期待するエラーの種類を変える予定）
    assertThrows(NullPointerException.class, () -> sut.searchStudent(id));
    // ②エラーで止まるので、コースの検索は呼ばれていないこと
    verify(repository, never()).searchStudentCourseList(any());
    verify(repository, never()).searchStudentCourseStatusList(any());
  }

  /**
   * 【異常系】新しい受講生を登録しようとして、受講生のしまいこみに失敗した場合のテストです。
   * 失敗したら、
   * ①「問題が起きたよ！」という知らせ（例外）が、そのまま外へ伝わる
   * ②コースをしまう作業には進まない
   * の2つを確かめます。
   * （※「途中で失敗したら、全部なかったことにする」という仕組み（@Transactional）は、
   * Springという別の道具の働きなので、この偽物を使ったテストでは確かめられません）
   */
  @Test
  void 受講生詳細の登録_受講生の登録で例外が発生した場合_例外が呼び出し元へ投げられコースは登録されないこと() {
    // 【事前準備】登録する受講生とコース（1件）を1セットにして用意する
    Student student = new Student();
    StudentCourse studentCourse = new StudentCourse();
    StudentDetail studentDetail = new StudentDetail(student, List.of(studentCourse), new ArrayList<>());
    // 受講生の登録で、DBエラーが起きたことにする
    // （戻り値のないメソッドに「エラーを出してね」と約束するときは、thenThrowではなく doThrow を使う）
    doThrow(new RuntimeException("DBエラー")).when(repository).registerStudent(student);

    // 【実行・検証】①エラーがそのまま呼び出し元に投げられること
    assertThrows(RuntimeException.class, () -> sut.registerStudent(studentDetail));
    // ②受講生の登録でエラーになって止まるので、コースの登録は呼ばれていないこと
    verify(repository, never()).registerStudentCourse(any());
  }

  /**
   * 【異常系】受講生の情報を書きかえようとして、受講生の書きかえに失敗した場合のテストです。
   * 失敗したら、
   * ①「問題が起きたよ！」という知らせ（例外）が、そのまま外へ伝わる
   * ②コースを書きかえる作業には進まない
   * の2つを確かめます。
   */
  @Test
  void 受講生詳細の更新_受講生の更新で例外が発生した場合_例外が呼び出し元へ投げられコースは更新されないこと() {
    // 【事前準備】更新する受講生とコース（1件）を1セットにして用意する
    Student student = new Student();
    student.setId(999);
    StudentCourse studentCourse = new StudentCourse();
    studentCourse.setId(201);
    StudentDetail studentDetail = new StudentDetail(student, List.of(studentCourse), new ArrayList<>());
    // 更新前の確認は通ることにする
    when(repository.searchStudent(999)).thenReturn(student);
    when(repository.searchStudentCourseList(999)).thenReturn(List.of(studentCourse));
    // 受講生の更新で、DBエラーが起きたことにする（戻り値がないので doThrow を使う）
    doThrow(new RuntimeException("DBエラー")).when(repository).updateStudent(student);

    // 【実行・検証】①エラーがそのまま呼び出し元に投げられること
    assertThrows(RuntimeException.class, () -> sut.updateStudent(studentDetail));
    // ②受講生の更新でエラーになって止まるので、コースの更新は呼ばれていないこと
    verify(repository, never()).updateStudentCourse(any());
  }

  /**
   * 【異常系】存在しない受講生を更新しようとした場合、例外になり、何も更新されないことを確認するテストです。
   */
  @Test
  void 受講生詳細の更新_受講生が存在しない場合_StudentNotFoundExceptionが発生し更新は呼ばれないこと() {
    Student student = new Student();
    student.setId(999);
    StudentDetail studentDetail =
        new StudentDetail(student, List.of(new StudentCourse()), new ArrayList<>());
    when(repository.searchStudent(999)).thenReturn(null);

    assertThrows(StudentNotFoundException.class, () -> sut.updateStudent(studentDetail));
    verify(repository, never()).updateStudent(any());
    verify(repository, never()).updateStudentCourse(any());
  }

  /**
   * 【異常系】別の受講生のコースが含まれる場合、例外になり、何も更新されないことを確認するテストです。
   * 正しいコースが先に並んでいても、そのコースも更新されません。
   */
  @Test
  void 受講生詳細の更新_他の受講生のコースが含まれる場合_StudentCourseNotFoundExceptionが発生し更新は呼ばれないこと() {
    Student student = new Student();
    student.setId(999);
    StudentCourse ownCourse = new StudentCourse();
    ownCourse.setId(201);
    StudentCourse otherCourse = new StudentCourse();
    otherCourse.setId(202);
    StudentDetail studentDetail =
        new StudentDetail(student, List.of(ownCourse, otherCourse), new ArrayList<>());
    when(repository.searchStudent(999)).thenReturn(student);
    when(repository.searchStudentCourseList(999)).thenReturn(List.of(ownCourse));

    assertThrows(StudentCourseNotFoundException.class, () -> sut.updateStudent(studentDetail));
    verify(repository, never()).updateStudent(any());
    verify(repository, never()).updateStudentCourse(any());
  }

  /**
   * 【正常系】新規登録のとき、各コースに仮申込の申込状況が登録されることのテストです。
   * リクエストに別の状態（受講終了）が入っていても、使われずに仮申込で登録されることも確かめます。
   */
  @Test
  void 受講生詳細の登録_各コースに仮申込の申込状況が登録され_リクエストの申込状況は使われないこと() {
    // 【事前準備】
    Student student = new Student();
    student.setId(999);
    StudentCourse studentCourse = new StudentCourse();
    // 本物ならDBが採番するコースidを、先にセットしておく
    studentCourse.setId(201);
    // リクエストに、わざと「受講終了」の申込状況を入れておく
    StudentCourseStatus requestStatus = new StudentCourseStatus();
    requestStatus.setStudentCourseId(201);
    requestStatus.setStatus(ApplicationStatus.COMPLETED);
    StudentDetail studentDetail =
        new StudentDetail(student, List.of(studentCourse), List.of(requestStatus));

    // 【実行】
    StudentDetail actual = sut.registerStudent(studentDetail);

    // 【検証】登録された申込状況を、ArgumentCaptorで受け取って中身を調べる
    ArgumentCaptor<StudentCourseStatus> captor = ArgumentCaptor.forClass(StudentCourseStatus.class);
    verify(repository, times(1)).registerStudentCourseStatus(captor.capture());
    StudentCourseStatus registered = captor.getValue();
    // ①コースのidに紐づいていること
    assertEquals(201, registered.getStudentCourseId());
    // ②リクエストの「受講終了」ではなく、仮申込であること
    assertEquals(ApplicationStatus.TEMPORARY, registered.getStatus());
    // ③返す受講生詳細にも、登録した申込状況だけが入っていること
    assertEquals(List.of(registered), actual.getStudentCourseStatusList());
  }

  /**
   * 【異常系】コースの登録に失敗した場合、申込状況は登録されないことのテストです。
   */
  @Test
  void 受講生詳細の登録_コースの登録で例外が発生した場合_例外が投げられ申込状況は登録されないこと() {
    Student student = new Student();
    StudentCourse studentCourse = new StudentCourse();
    StudentDetail studentDetail = new StudentDetail(student, List.of(studentCourse), new ArrayList<>());
    doThrow(new RuntimeException("DBエラー")).when(repository).registerStudentCourse(studentCourse);

    assertThrows(RuntimeException.class, () -> sut.registerStudent(studentDetail));
    verify(repository, never()).registerStudentCourseStatus(any());
  }

  /**
   * 【正常系】申込状況を、先の状態へ変更できることのテストです。
   */
  @Test
  void 申込状況の変更_先の状態へ変更でき_更新が1回呼ばれること() {
    // 【事前準備】受講生1のコース3は「本申込」
    StudentCourseStatus studentCourseStatus = new StudentCourseStatus();
    studentCourseStatus.setStudentCourseId(3);
    studentCourseStatus.setStatus(ApplicationStatus.CONFIRMED);
    when(repository.searchStudentCourseStatus(1, 3)).thenReturn(studentCourseStatus);

    // 【実行】「受講中」へ変更する
    StudentCourseStatus actual = sut.updateStudentCourseStatus(1, 3, ApplicationStatus.IN_PROGRESS);

    // 【検証】
    // ①返ってきた申込状況が「受講中」になっていること
    assertEquals(ApplicationStatus.IN_PROGRESS, actual.getStatus());
    // ②更新が、変更後の申込状況で、1回呼ばれたこと
    verify(repository, times(1)).updateStudentCourseStatus(studentCourseStatus);
  }

  /**
   * 【異常系】コースが見つからない（存在しない、または別の受講生のもの）場合のテストです。
   */
  @Test
  void 申込状況の変更_コースが見つからない場合_StudentCourseNotFoundExceptionが発生し更新は呼ばれないこと() {
    // 【事前準備】検索しても見つからない（null）ことにする
    when(repository.searchStudentCourseStatus(1, 999)).thenReturn(null);

    // 【実行・検証】
    assertThrows(StudentCourseNotFoundException.class,
        () -> sut.updateStudentCourseStatus(1, 999, ApplicationStatus.CONFIRMED));
    verify(repository, never()).updateStudentCourseStatus(any());
  }

  /**
   * 【異常系】前の状態へ戻そうとした場合のテストです。
   */
  @Test
  void 申込状況の変更_前の状態へ戻そうとした場合_InvalidStatusChangeExceptionが発生し更新は呼ばれないこと() {
    // 【事前準備】受講生1のコース1は「受講終了」
    StudentCourseStatus studentCourseStatus = new StudentCourseStatus();
    studentCourseStatus.setStudentCourseId(1);
    studentCourseStatus.setStatus(ApplicationStatus.COMPLETED);
    when(repository.searchStudentCourseStatus(1, 1)).thenReturn(studentCourseStatus);

    // 【実行・検証】「本申込」へ戻そうとすると、例外になる
    assertThrows(InvalidStatusChangeException.class,
        () -> sut.updateStudentCourseStatus(1, 1, ApplicationStatus.CONFIRMED));
    // 更新は呼ばれず、状態も「受講終了」のままであること
    verify(repository, never()).updateStudentCourseStatus(any());
    assertEquals(ApplicationStatus.COMPLETED, studentCourseStatus.getStatus());
  }
}
