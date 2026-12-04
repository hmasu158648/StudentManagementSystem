package raisetech.StudentManagementSystem.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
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
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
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
 * StudentService（業務処理）の単体テストです。
 * 本物のDBは使わず、Mockito（モック＝偽物の部品）でRepositoryとConverterを置き換えて、
 * 「Serviceが必要な部品を正しく呼び出しているか」を確認します。
 */
@ExtendWith(MockitoExtension.class)
class StudentServiceTest {

  @Mock
  private StudentRepository repository;

  @Mock
  private StudentConverter converter;

  private StudentService sut;

  @BeforeEach
  void before() {
    sut = new StudentService(repository, converter);
  }

  @Test
  void 受講生詳細の一覧検索_受け取った条件でリポジトリを呼び_コンバーターの処理が適切に呼び出せていること() {
    StudentSearchCondition condition = new StudentSearchCondition();
    condition.setName("山田");
    List<Student> studentList = new ArrayList<>();
    List<StudentCourse> studentCourseList = new ArrayList<>();
    List<StudentCourseStatus> studentCourseStatusList = new ArrayList<>();
    when(repository.search(condition)).thenReturn(studentList);
    when(repository.searchAllStudentCoursesList()).thenReturn(studentCourseList);
    when(repository.searchAllStudentCourseStatusList()).thenReturn(studentCourseStatusList);

    sut.searchStudentList(condition);

    verify(repository, times(1)).search(condition);
    verify(repository, times(1)).searchAllStudentCoursesList();
    verify(repository, times(1)).searchAllStudentCourseStatusList();
    verify(converter, times(1))
        .convertStudentDetails(studentList, studentCourseList, studentCourseStatusList);
  }

  @Test
  void 受講生詳細の検索_リポジトリの処理が適切に呼び出せていること() {
    Integer id = 999;
    Student student = new Student();
    student.setId(id);
    List<StudentCourse> studentCourseList = new ArrayList<>();
    List<StudentCourseStatus> studentCourseStatusList = new ArrayList<>();
    when(repository.searchStudentCourseStatusList(id)).thenReturn(studentCourseStatusList);
    when(repository.searchStudent(id)).thenReturn(student);
    when(repository.searchStudentCourseList(id)).thenReturn(studentCourseList);

    StudentDetail actual = sut.searchStudent(id);

    verify(repository, times(1)).searchStudent(id);
    verify(repository, times(1)).searchStudentCourseList(id);
    verify(repository, times(1)).searchStudentCourseStatusList(id);
    assertEquals(student, actual.getStudent());
    assertEquals(studentCourseList, actual.getStudentCourseList());
    assertEquals(studentCourseStatusList, actual.getStudentCourseStatusList());
  }

  @Test
  void 受講生詳細の登録_受講生とコースが登録され_コースに受講生IDと開始日時と終了日時が設定されること() {
    Student student = new Student();
    student.setId(999);
    student.setIsDeleted(true);
    StudentCourse studentCourse = new StudentCourse();
    studentCourse.setId(201);
    StudentDetail studentDetail = new StudentDetail(student, List.of(studentCourse), new ArrayList<>());

    LocalDateTime before = LocalDateTime.now();
    sut.registerStudent(studentDetail);
    LocalDateTime after = LocalDateTime.now();

    verify(repository, times(1)).registerStudent(student);
    verify(repository, times(1)).registerStudentCourse(studentCourse);
    verify(repository, times(1)).registerStudentCourseStatus(any(StudentCourseStatus.class));
    assertFalse(student.getIsDeleted());
    assertEquals(999, studentCourse.getStudentId());
    LocalDateTime startAt = studentCourse.getCourseStartAt();
    assertTrue(!startAt.isBefore(before) && !startAt.isAfter(after));
    assertEquals(startAt.plusYears(1), studentCourse.getCourseEndAt());
  }

  @Test
  void 受講生詳細の更新_リポジトリの処理が適切に呼び出せていること() {
    Student student = new Student();
    student.setId(999);
    StudentCourse studentCourse = new StudentCourse();
    studentCourse.setId(201);
    StudentDetail studentDetail = new StudentDetail(student, List.of(studentCourse), new ArrayList<>());
    when(repository.searchStudent(999)).thenReturn(student);
    when(repository.searchStudentCourseList(999)).thenReturn(List.of(studentCourse));

    sut.updateStudent(studentDetail);

    verify(repository, times(1)).updateStudent(student);
    verify(repository, times(1)).updateStudentCourse(studentCourse);
    verify(repository, never()).updateStudentCourseStatus(any());
  }

  @Test
  void 受講生詳細の一覧検索_受講生の全件取得で例外が発生した場合_例外が投げられ後続の処理は呼ばれないこと() {
    StudentSearchCondition condition = new StudentSearchCondition();
    when(repository.search(condition)).thenThrow(new RuntimeException("DBエラー"));

    assertThrows(RuntimeException.class, () -> sut.searchStudentList(condition));
    verify(repository, never()).searchAllStudentCoursesList();
    verify(repository, never()).searchAllStudentCourseStatusList();
    verify(converter, never()).convertStudentDetails(any(), any(), any());
  }

  @Test
  void 受講生詳細の検索_存在しないIDの場合_StudentNotFoundExceptionが発生しコース検索は呼ばれないこと() {
    Integer id = 999;
    when(repository.searchStudent(id)).thenReturn(null);

    StudentNotFoundException exception =
        assertThrows(StudentNotFoundException.class, () -> sut.searchStudent(id));
    assertEquals("受講生ID 999 の受講生は見つかりません。", exception.getMessage());
    verify(repository, never()).searchStudentCourseList(any());
    verify(repository, never()).searchStudentCourseStatusList(any());
  }

  @Test
  void 受講生詳細の登録_受講生の登録で例外が発生した場合_例外が呼び出し元へ投げられコースは登録されないこと() {
    Student student = new Student();
    StudentCourse studentCourse = new StudentCourse();
    StudentDetail studentDetail = new StudentDetail(student, List.of(studentCourse), new ArrayList<>());
    doThrow(new RuntimeException("DBエラー")).when(repository).registerStudent(student);

    assertThrows(RuntimeException.class, () -> sut.registerStudent(studentDetail));
    verify(repository, never()).registerStudentCourse(any());
  }

  @Test
  void 受講生詳細の更新_受講生の更新で例外が発生した場合_例外が呼び出し元へ投げられコースは更新されないこと() {
    Student student = new Student();
    student.setId(999);
    StudentCourse studentCourse = new StudentCourse();
    studentCourse.setId(201);
    StudentDetail studentDetail = new StudentDetail(student, List.of(studentCourse), new ArrayList<>());
    when(repository.searchStudent(999)).thenReturn(student);
    when(repository.searchStudentCourseList(999)).thenReturn(List.of(studentCourse));
    doThrow(new RuntimeException("DBエラー")).when(repository).updateStudent(student);

    assertThrows(RuntimeException.class, () -> sut.updateStudent(studentDetail));
    verify(repository, never()).updateStudentCourse(any());
  }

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

  @Test
  void 受講生詳細の登録_各コースに仮申込の申込状況が登録され_リクエストの申込状況は使われないこと() {
    Student student = new Student();
    student.setId(999);
    StudentCourse studentCourse = new StudentCourse();
    studentCourse.setId(201);
    StudentCourseStatus requestStatus = new StudentCourseStatus();
    requestStatus.setStudentCourseId(201);
    requestStatus.setStatus(ApplicationStatus.COMPLETED);
    StudentDetail studentDetail =
        new StudentDetail(student, List.of(studentCourse), List.of(requestStatus));

    StudentDetail actual = sut.registerStudent(studentDetail);

    ArgumentCaptor<StudentCourseStatus> captor = ArgumentCaptor.forClass(StudentCourseStatus.class);
    verify(repository, times(1)).registerStudentCourseStatus(captor.capture());
    StudentCourseStatus registered = captor.getValue();
    assertEquals(201, registered.getStudentCourseId());
    assertEquals(ApplicationStatus.TEMPORARY, registered.getStatus());
    assertEquals(List.of(registered), actual.getStudentCourseStatusList());
  }

  @Test
  void 受講生詳細の登録_コースの登録で例外が発生した場合_例外が投げられ申込状況は登録されないこと() {
    Student student = new Student();
    StudentCourse studentCourse = new StudentCourse();
    StudentDetail studentDetail = new StudentDetail(student, List.of(studentCourse), new ArrayList<>());
    doThrow(new RuntimeException("DBエラー")).when(repository).registerStudentCourse(studentCourse);

    assertThrows(RuntimeException.class, () -> sut.registerStudent(studentDetail));
    verify(repository, never()).registerStudentCourseStatus(any());
  }

  @Test
  void 申込状況の変更_先の状態へ変更でき_更新が1回呼ばれること() {
    StudentCourseStatus studentCourseStatus = new StudentCourseStatus();
    studentCourseStatus.setStudentCourseId(3);
    studentCourseStatus.setStatus(ApplicationStatus.CONFIRMED);
    when(repository.searchStudentCourseStatus(1, 3)).thenReturn(studentCourseStatus);

    StudentCourseStatus actual = sut.updateStudentCourseStatus(1, 3, ApplicationStatus.IN_PROGRESS);

    assertEquals(ApplicationStatus.IN_PROGRESS, actual.getStatus());
    verify(repository, times(1)).updateStudentCourseStatus(studentCourseStatus);
  }

  @Test
  void 申込状況の変更_コースが見つからない場合_StudentCourseNotFoundExceptionが発生し更新は呼ばれないこと() {
    when(repository.searchStudentCourseStatus(1, 999)).thenReturn(null);

    assertThrows(StudentCourseNotFoundException.class,
        () -> sut.updateStudentCourseStatus(1, 999, ApplicationStatus.CONFIRMED));
    verify(repository, never()).updateStudentCourseStatus(any());
  }

  @Test
  void 申込状況の変更_前の状態へ戻そうとした場合_InvalidStatusChangeExceptionが発生し更新は呼ばれないこと() {
    StudentCourseStatus studentCourseStatus = new StudentCourseStatus();
    studentCourseStatus.setStudentCourseId(1);
    studentCourseStatus.setStatus(ApplicationStatus.COMPLETED);
    when(repository.searchStudentCourseStatus(1, 1)).thenReturn(studentCourseStatus);

    assertThrows(InvalidStatusChangeException.class,
        () -> sut.updateStudentCourseStatus(1, 1, ApplicationStatus.CONFIRMED));
    verify(repository, never()).updateStudentCourseStatus(any());
    assertEquals(ApplicationStatus.COMPLETED, studentCourseStatus.getStatus());
  }

  @Test
  void コースの追加_初期値をセットしてコース_申込状況の順に登録し_受講生詳細を返すこと() {
    Student student = new Student();
    student.setId(1);
    student.setIsDeleted(false);
    when(repository.searchStudent(1)).thenReturn(student);
    // 登録時にデータベースがidを採番する動きを再現する
    doAnswer(invocation -> {
      StudentCourse registered = invocation.getArgument(0);
      registered.setId(5);
      return null;
    }).when(repository).registerStudentCourse(any(StudentCourse.class));
    List<StudentCourse> courseList = List.of(new StudentCourse());
    List<StudentCourseStatus> statusList = List.of(new StudentCourseStatus());
    when(repository.searchStudentCourseList(1)).thenReturn(courseList);
    when(repository.searchStudentCourseStatusList(1)).thenReturn(statusList);

    StudentCourse studentCourse = new StudentCourse();
    studentCourse.setId(99);
    studentCourse.setStudentId(2);
    studentCourse.setCourseName("AWSコース");

    StudentDetail actual = sut.addStudentCourse(1, studentCourse);

    InOrder inOrder = inOrder(repository);
    inOrder.verify(repository).registerStudentCourse(studentCourse);
    ArgumentCaptor<StudentCourseStatus> statusCaptor =
        ArgumentCaptor.forClass(StudentCourseStatus.class);
    inOrder.verify(repository).registerStudentCourseStatus(statusCaptor.capture());

    assertEquals(1, studentCourse.getStudentId());
    assertEquals(studentCourse.getCourseStartAt().plusYears(1), studentCourse.getCourseEndAt());
    assertEquals(5, statusCaptor.getValue().getStudentCourseId());
    assertEquals(ApplicationStatus.TEMPORARY, statusCaptor.getValue().getStatus());
    assertEquals(student, actual.getStudent());
    assertEquals(courseList, actual.getStudentCourseList());
    assertEquals(statusList, actual.getStudentCourseStatusList());
  }

  @Test
  void コースの追加_受講生が存在しない場合_StudentNotFoundExceptionが発生し登録は呼ばれないこと() {
    when(repository.searchStudent(999)).thenReturn(null);

    assertThrows(StudentNotFoundException.class,
        () -> sut.addStudentCourse(999, new StudentCourse()));
    verify(repository, never()).registerStudentCourse(any());
    verify(repository, never()).registerStudentCourseStatus(any());
  }

  @Test
  void コースの追加_受講生が論理削除済みの場合_StudentNotFoundExceptionが発生し登録は呼ばれないこと() {
    Student student = new Student();
    student.setId(1);
    student.setIsDeleted(true);
    when(repository.searchStudent(1)).thenReturn(student);

    assertThrows(StudentNotFoundException.class,
        () -> sut.addStudentCourse(1, new StudentCourse()));
    verify(repository, never()).registerStudentCourse(any());
    verify(repository, never()).registerStudentCourseStatus(any());
  }

  @Test
  void コースの追加_同じ名前のコースを持っている場合_DuplicateStudentCourseExceptionが発生し登録は呼ばれないこと() {
    Student student = new Student();
    student.setId(1);
    student.setIsDeleted(false);
    when(repository.searchStudent(1)).thenReturn(student);
    StudentCourse existing = new StudentCourse();
    existing.setCourseName("AWSコース");
    when(repository.searchStudentCourseList(1)).thenReturn(List.of(existing));

    StudentCourse studentCourse = new StudentCourse();
    studentCourse.setCourseName("AWSコース");

    assertThrows(DuplicateStudentCourseException.class,
        () -> sut.addStudentCourse(1, studentCourse));
    verify(repository, never()).registerStudentCourse(any());
    verify(repository, never()).registerStudentCourseStatus(any());
  }

  @Test
  void コースの削除_申込状況_コースの順に削除が呼ばれること() {
    StudentCourse studentCourse = new StudentCourse();
    studentCourse.setId(3);
    when(repository.searchStudentCourseList(1)).thenReturn(List.of(studentCourse));

    sut.deleteStudentCourse(1, 3);

    InOrder inOrder = inOrder(repository);
    inOrder.verify(repository).deleteStudentCourseStatus(3);
    inOrder.verify(repository).deleteStudentCourse(3);
  }

  @Test
  void コースの削除_その受講生のコースでない場合_StudentCourseNotFoundExceptionが発生し削除は呼ばれないこと() {
    StudentCourse studentCourse = new StudentCourse();
    studentCourse.setId(3);
    when(repository.searchStudentCourseList(1)).thenReturn(List.of(studentCourse));

    assertThrows(StudentCourseNotFoundException.class, () -> sut.deleteStudentCourse(1, 4));
    verify(repository, never()).deleteStudentCourseStatus(any());
    verify(repository, never()).deleteStudentCourse(any());
  }

  @Test
  void コースの削除_受講生にコースがない場合_StudentCourseNotFoundExceptionが発生し削除は呼ばれないこと() {
    when(repository.searchStudentCourseList(999)).thenReturn(List.of());

    assertThrows(StudentCourseNotFoundException.class, () -> sut.deleteStudentCourse(999, 3));
    verify(repository, never()).deleteStudentCourseStatus(any());
    verify(repository, never()).deleteStudentCourse(any());
  }
}
