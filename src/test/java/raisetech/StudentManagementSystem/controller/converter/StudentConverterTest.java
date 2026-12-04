package raisetech.StudentManagementSystem.controller.converter;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import raisetech.StudentManagementSystem.data.ApplicationStatus;
import raisetech.StudentManagementSystem.data.Student;
import raisetech.StudentManagementSystem.data.StudentCourse;
import raisetech.StudentManagementSystem.data.StudentCourseStatus;
import raisetech.StudentManagementSystem.domain.StudentDetail;

/**
 * StudentConverter（受講生とコース情報を、受講生詳細にまとめる係）のテストクラスです。
 * Springやデータベースは使わず、StudentConverterを直接 new して動きを確かめます。
 */
class StudentConverterTest {

  private StudentConverter sut;

  @BeforeEach
  void before() {
    sut = new StudentConverter();
  }

  @Test
  void 受講生一覧とコース情報から_受講生ごとの詳細情報を作成できること() {
    Integer id = 999;
    Student student = new Student();
    student.setId(id);

    StudentCourse studentCourse = new StudentCourse();
    studentCourse.setStudentId(id);

    List<StudentDetail> actual = sut.convertStudentDetails(List.of(student), List.of(studentCourse), List.of());

    assertThat(actual).hasSize(1);
    assertThat(actual.get(0).getStudent()).isEqualTo(student);
    assertThat(actual.get(0).getStudentCourseList()).containsExactly(studentCourse);
  }

  @Test
  void 受講生一覧とコース情報から_受講生IDが一致するコースだけが割り当てられること() {
    Integer id = 999;
    Integer otherId = 111;

    Student student = new Student();
    student.setId(id);

    StudentCourse studentCourse = new StudentCourse();
    studentCourse.setStudentId(id);

    StudentCourse otherStudentCourse = new StudentCourse();
    otherStudentCourse.setStudentId(otherId);

    List<StudentDetail> actual = sut.convertStudentDetails(List.of(student), List.of(otherStudentCourse, studentCourse), List.of());

    assertThat(actual).hasSize(1);
    assertThat(actual.get(0).getStudent()).isEqualTo(student);
    assertThat(actual.get(0).getStudentCourseList()).containsExactly(studentCourse);
  }

  @Test
  void 受講生一覧とコースと申込状況から_受講生のコースに紐づく申込状況だけが割り当てられること() {
    Student student = new Student();
    student.setId(999);
    Student otherStudent = new Student();
    otherStudent.setId(111);

    StudentCourse studentCourse = new StudentCourse();
    studentCourse.setId(1);
    studentCourse.setStudentId(999);

    StudentCourse otherStudentCourse = new StudentCourse();
    otherStudentCourse.setId(2);
    otherStudentCourse.setStudentId(111);

    StudentCourseStatus studentCourseStatus = new StudentCourseStatus();
    studentCourseStatus.setStudentCourseId(1);
    studentCourseStatus.setStatus(ApplicationStatus.CONFIRMED);

    StudentCourseStatus otherStudentCourseStatus = new StudentCourseStatus();
    otherStudentCourseStatus.setStudentCourseId(2);
    otherStudentCourseStatus.setStatus(ApplicationStatus.COMPLETED);

    List<StudentDetail> actual = sut.convertStudentDetails(
        List.of(student, otherStudent),
        List.of(otherStudentCourse, studentCourse),
        List.of(otherStudentCourseStatus, studentCourseStatus));

    assertThat(actual).hasSize(2);
    assertThat(actual.get(0).getStudentCourseStatusList()).containsExactly(studentCourseStatus);
    assertThat(actual.get(1).getStudentCourseStatusList()).containsExactly(otherStudentCourseStatus);
  }

  @Test
  void 受講生が複数のコースを持つ場合_すべてのコースの申込状況が割り当てられること() {
    Student student = new Student();
    student.setId(999);

    StudentCourse course1 = new StudentCourse();
    course1.setId(1);
    course1.setStudentId(999);
    StudentCourse course2 = new StudentCourse();
    course2.setId(2);
    course2.setStudentId(999);

    StudentCourseStatus status1 = new StudentCourseStatus();
    status1.setStudentCourseId(1);
    status1.setStatus(ApplicationStatus.TEMPORARY);
    StudentCourseStatus status2 = new StudentCourseStatus();
    status2.setStudentCourseId(2);
    status2.setStatus(ApplicationStatus.IN_PROGRESS);

    List<StudentDetail> actual = sut.convertStudentDetails(
        List.of(student), List.of(course1, course2), List.of(status1, status2));

    assertThat(actual).hasSize(1);
    assertThat(actual.get(0).getStudentCourseStatusList())
        .containsExactlyInAnyOrder(status1, status2);
  }
}
