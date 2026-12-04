package raisetech.StudentManagementSystem.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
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
import raisetech.StudentManagementSystem.service.StudentService;

/**
 * StudentController（リクエストの受付窓口）のテストクラスです。
 * 本物のサーバーやDBは起動せず、擬似的にHTTPリクエストを送って、
 * 「URLに対して正しいステータスが返るか」「Serviceを正しく呼び出しているか」を確認します。
 * あわせて、受講生（Student）と受講生コース情報（StudentCourse）の入力チェック（ルールを守っているか）も確認します。
 */
@WebMvcTest(StudentController.class)
class StudentControllerTest {

  private static final String VALID_STUDENT_DETAIL_JSON = """
      {
        "student": {
          "name": "山田太郎",
          "kanaName": "ヤマダタロウ",
          "email": "taro@example.com"
        },
        "studentCourseList": [
          { "courseName": "Javaコース" }
        ]
      }
      """;

  private static final String INVALID_STUDENT_DETAIL_JSON = """
      {
        "student": {
          "name": "山田太郎",
          "kanaName": "やまだたろう",
          "email": "taro@example.com"
        },
        "studentCourseList": [
          { "courseName": "Javaコース" }
        ]
      }
      """;

  private static final String NO_COURSE_LIST_STUDENT_DETAIL_JSON = """
      {
        "student": {
          "name": "山田太郎",
          "kanaName": "ヤマダタロウ",
          "email": "taro@example.com"
        }
      }
      """;

  private static final String NO_STUDENT_STUDENT_DETAIL_JSON = """
      {
        "studentCourseList": [
          { "courseName": "Javaコース" }
        ]
      }
      """;

  @Autowired
  private MockMvc mockMvc;

  @MockitoBean
  private StudentService service;

  private Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

  @Test
  void 受講生詳細の一覧検索が条件なしで実行できて_空の条件でサービスが1回呼ばれること() throws Exception {
    mockMvc.perform(get("/studentList"))
        .andExpect(status().isOk());

    ArgumentCaptor<StudentSearchCondition> captor =
        ArgumentCaptor.forClass(StudentSearchCondition.class);
    verify(service, times(1)).searchStudentList(captor.capture());
    assertThat(captor.getValue()).isEqualTo(new StudentSearchCondition());
  }

  @Test
  void 受講生詳細の一覧検索で_クエリパラメータが検索条件としてサービスに渡ること() throws Exception {
    mockMvc.perform(get("/studentList")
            .param("name", "山田")
            .param("kanaName", "ヤマダ")
            .param("area", "大阪府")
            .param("sex", "男性")
            .param("minAge", "20")
            .param("maxAge", "30")
            .param("courseName", "Java")
            .param("status", "IN_PROGRESS"))
        .andExpect(status().isOk());

    ArgumentCaptor<StudentSearchCondition> captor =
        ArgumentCaptor.forClass(StudentSearchCondition.class);
    verify(service, times(1)).searchStudentList(captor.capture());
    StudentSearchCondition actual = captor.getValue();
    assertThat(actual.getName()).isEqualTo("山田");
    assertThat(actual.getKanaName()).isEqualTo("ヤマダ");
    assertThat(actual.getArea()).isEqualTo("大阪府");
    assertThat(actual.getSex()).isEqualTo("男性");
    assertThat(actual.getMinAge()).isEqualTo(20);
    assertThat(actual.getMaxAge()).isEqualTo(30);
    assertThat(actual.getCourseName()).isEqualTo("Java");
    assertThat(actual.getStatus()).isEqualTo(ApplicationStatus.IN_PROGRESS);
  }

  @Test
  void 受講生詳細の一覧検索で_年齢が負の数の場合_400が返りサービスは呼ばれないこと() throws Exception {
    mockMvc.perform(get("/studentList").param("minAge", "-1"))
        .andExpect(status().isBadRequest())
        .andExpect(content().string(startsWith("入力内容に誤りがあります。minAge：")));

    verify(service, never()).searchStudentList(any());
  }

  @Test
  void 受講生詳細の一覧検索で_年齢が数値でない場合_400が返りサービスは呼ばれないこと() throws Exception {
    mockMvc.perform(get("/studentList").param("maxAge", "abc"))
        .andExpect(status().isBadRequest())
        .andExpect(content().string("入力内容に誤りがあります。maxAge：値の形式が正しくありません"));

    verify(service, never()).searchStudentList(any());
  }

  @Test
  void 受講生詳細の一覧検索で_申込状況の名前が正しくない場合_400が返りサービスは呼ばれないこと() throws Exception {
    mockMvc.perform(get("/studentList").param("status", "ABC"))
        .andExpect(status().isBadRequest())
        .andExpect(content().string("入力内容に誤りがあります。status：値の形式が正しくありません"));

    verify(service, never()).searchStudentList(any());
  }

  @Test
  void 受講生詳細の検索が実行できて_サービスの検索がIDを渡して１回呼ばれること() throws Exception {
    Integer id = 1;
    mockMvc.perform(get("/student/{id}", id))
        .andExpect(status().isOk());

    verify(service, times(1)).searchStudent(id);
  }

  @Test
  void 受講生詳細の検索で_サービスから受け取った受講生詳細がJSONで返ること() throws Exception {
    Student student = createValidStudent();
    Integer id = 1;
    student.setId(id);
    StudentDetail studentDetail = new StudentDetail(student, List.of(), List.of());
    when(service.searchStudent(1)).thenReturn(studentDetail);

    mockMvc.perform(get("/student/{id}", id))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.student.id").value(1))
        .andExpect(jsonPath("$.student.name").value("山田太郎"));
  }

  @Test
  void 受講生詳細の検索で受講生が見つからない場合_404とメッセージが返ること() throws Exception {
    when(service.searchStudent(999))
        .thenThrow(new StudentNotFoundException("受講生ID 999 の受講生は見つかりません。"));

    mockMvc.perform(get("/student/{id}", 999))
        .andExpect(status().isNotFound())
        .andExpect(content().string("受講生ID 999 の受講生は見つかりません。"));
  }

  @Test
  void 受講生詳細の登録が実行できて_サービスの登録処理が１回呼ばれること() throws Exception {
    mockMvc.perform(post("/registerStudent")
            .contentType(MediaType.APPLICATION_JSON)
            .content(VALID_STUDENT_DETAIL_JSON))
        .andExpect(status().isOk());

    verify(service, times(1)).registerStudent(any(StudentDetail.class));
  }

  @Test
  void 受講生詳細の更新が実行できて_サービスの更新処理が1回呼ばれること() throws Exception {
    mockMvc.perform(put("/updateStudent")
            .contentType(MediaType.APPLICATION_JSON)
            .content(VALID_STUDENT_DETAIL_JSON))
        .andExpect(status().isOk());

    verify(service, times(1)).updateStudent(any(StudentDetail.class));
  }

  @Test
  void 受講生詳細の検索でIDに数字以外を指定した場合_400が返りサービスは呼ばれないこと() throws Exception {
    mockMvc.perform(get("/student/{id}", "abc"))
        .andExpect(status().isBadRequest());

    verify(service, never()).searchStudent(any());
  }

  @Test
  void 受講生詳細の登録で入力チェックに掛かった場合_400が返りサービスは呼ばれないこと() throws Exception {
    mockMvc.perform(post("/registerStudent")
            .contentType(MediaType.APPLICATION_JSON)
            .content(INVALID_STUDENT_DETAIL_JSON))
        .andExpect(status().isBadRequest());

    verify(service, never()).registerStudent(any());
  }

  @Test
  void 受講生詳細の更新で入力チェックに掛かった場合_400が返りサービスは呼ばれないこと() throws Exception {
    mockMvc.perform(put("/updateStudent")
            .contentType(MediaType.APPLICATION_JSON)
            .content(INVALID_STUDENT_DETAIL_JSON))
        .andExpect(status().isBadRequest());

    verify(service, never()).updateStudent(any());
  }

  @Test
  void 受講生詳細の登録でコース一覧がない場合_400が返りサービスは呼ばれないこと() throws Exception {
    mockMvc.perform(post("/registerStudent")
            .contentType(MediaType.APPLICATION_JSON)
            .content(NO_COURSE_LIST_STUDENT_DETAIL_JSON))
        .andExpect(status().isBadRequest())
        .andExpect(content().string(startsWith("入力内容に誤りがあります。studentCourseList：")));

    verify(service, never()).registerStudent(any());
  }

  @Test
  void 受講生詳細の更新でコース一覧がない場合_400が返りサービスは呼ばれないこと() throws Exception {
    mockMvc.perform(put("/updateStudent")
            .contentType(MediaType.APPLICATION_JSON)
            .content(NO_COURSE_LIST_STUDENT_DETAIL_JSON))
        .andExpect(status().isBadRequest())
        .andExpect(content().string(startsWith("入力内容に誤りがあります。studentCourseList：")));

    verify(service, never()).updateStudent(any());
  }

  @Test
  void 受講生詳細の登録で受講生の情報がない場合_400が返りサービスは呼ばれないこと() throws Exception {
    mockMvc.perform(post("/registerStudent")
            .contentType(MediaType.APPLICATION_JSON)
            .content(NO_STUDENT_STUDENT_DETAIL_JSON))
        .andExpect(status().isBadRequest())
        .andExpect(content().string(startsWith("入力内容に誤りがあります。student：")));

    verify(service, never()).registerStudent(any());
  }

  @Test
  void 受講生詳細の更新で受講生の情報がない場合_400が返りサービスは呼ばれないこと() throws Exception {
    mockMvc.perform(put("/updateStudent")
            .contentType(MediaType.APPLICATION_JSON)
            .content(NO_STUDENT_STUDENT_DETAIL_JSON))
        .andExpect(status().isBadRequest())
        .andExpect(content().string(startsWith("入力内容に誤りがあります。student：")));

    verify(service, never()).updateStudent(any());
  }

  @Test
  void 受講生詳細の更新で受講生が見つからない場合_404とメッセージが返ること() throws Exception {
    doThrow(new StudentNotFoundException("受講生が見つかりません。"))
        .when(service).updateStudent(any(StudentDetail.class));

    mockMvc.perform(put("/updateStudent")
            .contentType(MediaType.APPLICATION_JSON)
            .content(VALID_STUDENT_DETAIL_JSON))
        .andExpect(status().isNotFound())
        .andExpect(content().string("受講生が見つかりません。"));
  }

  @Test
  void 受講生詳細の検索でIDに0を指定した場合_400が返りサービスは呼ばれないこと() throws Exception {
    mockMvc.perform(get("/student/{id}", 0))
        .andExpect(status().isBadRequest())
        .andExpect(content().string(startsWith("入力内容に誤りがあります。")));

    verify(service, never()).searchStudent(any());
  }

  @Test
  void 申込状況の変更でIDに0を指定した場合_400が返りサービスは呼ばれないこと() throws Exception {
    mockMvc.perform(put("/students/{studentId}/courses/{courseId}/status", 0, 3)
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                { "status": "CONFIRMED" }
                """))
        .andExpect(status().isBadRequest())
        .andExpect(content().string(startsWith("入力内容に誤りがあります。")));

    verify(service, never()).updateStudentCourseStatus(any(), any(), any());
  }

  private Student createValidStudent() {
    Student student = new Student();
    student.setName("山田太郎");
    student.setKanaName("ヤマダタロウ");
    student.setEmail("taro@example.com");
    return student;
  }

  @Test
  void 申込状況の変更が実行できて_サービスの変更処理がIDと状態を渡して1回呼ばれること() throws Exception {
    StudentCourseStatus updated = new StudentCourseStatus();
    updated.setId(103);
    updated.setStudentCourseId(3);
    updated.setStatus(ApplicationStatus.IN_PROGRESS);
    when(service.updateStudentCourseStatus(1, 3, ApplicationStatus.IN_PROGRESS)).thenReturn(updated);

    mockMvc.perform(put("/students/{studentId}/courses/{courseId}/status", 1, 3)
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                { "status": "IN_PROGRESS" }
                """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.studentCourseId").value(3))
        .andExpect(jsonPath("$.status").value("IN_PROGRESS"));

    verify(service, times(1)).updateStudentCourseStatus(1, 3, ApplicationStatus.IN_PROGRESS);
  }

  @Test
  void 申込状況の変更で存在しない状態名を指定した場合_400が返りサービスは呼ばれないこと() throws Exception {
    mockMvc.perform(put("/students/{studentId}/courses/{courseId}/status", 1, 3)
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                { "status": "ABC" }
                """))
        .andExpect(status().isBadRequest())
        .andExpect(content().string("リクエストの内容を読み取れません。JSONの形式と値を確認してください。"));

    verify(service, never()).updateStudentCourseStatus(any(), any(), any());
  }

  @Test
  void 申込状況の変更で状態を指定しなかった場合_400が返りサービスは呼ばれないこと() throws Exception {
    mockMvc.perform(put("/students/{studentId}/courses/{courseId}/status", 1, 3)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{}"))
        .andExpect(status().isBadRequest())
        .andExpect(content().string(startsWith("入力内容に誤りがあります。status：")));

    verify(service, never()).updateStudentCourseStatus(any(), any(), any());
  }

  @Test
  void 申込状況の変更でコースが見つからない場合_404とメッセージが返ること() throws Exception {
    when(service.updateStudentCourseStatus(1, 999, ApplicationStatus.CONFIRMED))
        .thenThrow(new StudentCourseNotFoundException("コースが見つかりません。"));

    mockMvc.perform(put("/students/{studentId}/courses/{courseId}/status", 1, 999)
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                { "status": "CONFIRMED" }
                """))
        .andExpect(status().isNotFound())
        .andExpect(content().string("コースが見つかりません。"));
  }

  @Test
  void 申込状況の変更で前の状態へ戻そうとした場合_400とメッセージが返ること() throws Exception {
    when(service.updateStudentCourseStatus(1, 1, ApplicationStatus.CONFIRMED))
        .thenThrow(new InvalidStatusChangeException("前の状態へは戻せません。"));

    mockMvc.perform(put("/students/{studentId}/courses/{courseId}/status", 1, 1)
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                { "status": "CONFIRMED" }
                """))
        .andExpect(status().isBadRequest())
        .andExpect(content().string("前の状態へは戻せません。"));
  }

  @Test
  void コースの追加で_200と受講生詳細が返りServiceが呼ばれること() throws Exception {
    Student student = new Student();
    student.setId(1);
    StudentCourse studentCourse = new StudentCourse();
    studentCourse.setId(5);
    studentCourse.setCourseName("AWSコース");
    when(service.addStudentCourse(any(), any(StudentCourse.class)))
        .thenReturn(new StudentDetail(student, List.of(studentCourse), List.of()));

    mockMvc.perform(post("/students/{studentId}/courses", 1)
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                { "courseName": "AWSコース" }
                """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.student.id").value(1))
        .andExpect(jsonPath("$.studentCourseList[0].courseName").value("AWSコース"));

    verify(service, times(1)).addStudentCourse(any(), any(StudentCourse.class));
  }

  @Test
  void コースの追加で受講生が見つからない場合_404とメッセージが返ること() throws Exception {
    when(service.addStudentCourse(any(), any(StudentCourse.class)))
        .thenThrow(new StudentNotFoundException("受講生が見つかりません。"));

    mockMvc.perform(post("/students/{studentId}/courses", 999)
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                { "courseName": "AWSコース" }
                """))
        .andExpect(status().isNotFound())
        .andExpect(content().string("受講生が見つかりません。"));
  }

  @Test
  void コースの追加で同じ名前のコースがある場合_409とメッセージが返ること() throws Exception {
    when(service.addStudentCourse(any(), any(StudentCourse.class)))
        .thenThrow(new DuplicateStudentCourseException("同じ名前のコースがあります。"));

    mockMvc.perform(post("/students/{studentId}/courses", 1)
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                { "courseName": "AWSコース" }
                """))
        .andExpect(status().isConflict())
        .andExpect(content().string("同じ名前のコースがあります。"));
  }

  @Test
  void コースの追加でIDが0以下の場合_400が返りServiceは呼ばれないこと() throws Exception {
    mockMvc.perform(post("/students/{studentId}/courses", 0)
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                { "courseName": "AWSコース" }
                """))
        .andExpect(status().isBadRequest());

    verify(service, never()).addStudentCourse(any(), any());
  }

  @Test
  void コースの追加でコース名が空の場合_400が返りServiceは呼ばれないこと() throws Exception {
    mockMvc.perform(post("/students/{studentId}/courses", 1)
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                { "courseName": "" }
                """))
        .andExpect(status().isBadRequest());

    verify(service, never()).addStudentCourse(any(), any());
  }

  @Test
  void コースの削除で_200とメッセージが返りServiceが呼ばれること() throws Exception {
    mockMvc.perform(delete("/students/{studentId}/courses/{courseId}", 1, 3))
        .andExpect(status().isOk())
        .andExpect(content().string("削除処理が成功しました"));

    verify(service, times(1)).deleteStudentCourse(1, 3);
  }

  @Test
  void コースの削除でコースが見つからない場合_404とメッセージが返ること() throws Exception {
    doThrow(new StudentCourseNotFoundException("コースが見つかりません。"))
        .when(service).deleteStudentCourse(1, 999);

    mockMvc.perform(delete("/students/{studentId}/courses/{courseId}", 1, 999))
        .andExpect(status().isNotFound())
        .andExpect(content().string("コースが見つかりません。"));
  }

  @Test
  void コースの削除でIDが0以下の場合_400が返りServiceは呼ばれないこと() throws Exception {
    mockMvc.perform(delete("/students/{studentId}/courses/{courseId}", 1, 0))
        .andExpect(status().isBadRequest());

    verify(service, never()).deleteStudentCourse(any(), any());
  }

  @Test
  void 受講生詳細の受講生で適切な値を入力した時に入力チェックに異常が発生しないこと() {
    Student student = createValidStudent();

    Set<ConstraintViolation<Student>> violations = validator.validate(student);

    assertThat(violations.size()).isEqualTo(0);
  }

  @Test
  void 受講生コース情報で適切な値を入力した時に入力チェックに異常が発生しないこと() {
    StudentCourse studentCourse = new StudentCourse();
    studentCourse.setCourseName("Javaコース");

    Set<ConstraintViolation<StudentCourse>> violations = validator.validate(studentCourse);

    assertThat(violations.size()).isEqualTo(0);
  }

  @Test
  void 受講生詳細の受講生でふりがなにカタカナ以外を用いた時に入力チェックに掛かること() {
    Student student = createValidStudent();
    student.setKanaName("やまだたろう");

    Set<ConstraintViolation<Student>> violations = validator.validate(student);

    assertThat(violations.size()).isEqualTo(1);
    assertThat(violations)
        .extracting(violation -> violation.getPropertyPath().toString())
        .containsOnly("kanaName");
  }

  @Test
  void 受講生コース情報でコース名が空の時に入力チェックに掛かること() {
    StudentCourse studentCourse = new StudentCourse();
    studentCourse.setCourseName("");

    Set<ConstraintViolation<StudentCourse>> violations = validator.validate(studentCourse);

    assertThat(violations.size()).isEqualTo(1);
    assertThat(violations)
        .extracting(violation -> violation.getPropertyPath().toString())
        .containsOnly("courseName");
  }
}
