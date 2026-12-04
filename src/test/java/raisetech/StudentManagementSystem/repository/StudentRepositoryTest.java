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
 */
@MybatisTest
class StudentRepositoryTest {

  @Autowired
  private StudentRepository sut;

  @Test
  void 受講生の全件検索がおこなえること() {
    List<Student> actual = sut.search();
    assertThat(actual.size()).isEqualTo(16);
  }

  @Test
  void 受講生をidで1人検索できること() {
    Student actual = sut.searchStudent(1);

    assertThat(actual.getName()).isEqualTo("山田太郎");
  }

  @Test
  void 受講生コースの全件検索がおこなえること() {
    List<StudentCourse> actual = sut.searchAllStudentCoursesList();
    assertThat(actual.size()).isEqualTo(23);
  }

  @Test
  void 受講生IDに紐づく受講生コース情報を検索できること() {

    List<StudentCourse> actual = sut.searchStudentCourseList(1);

    assertThat(actual.size()).isEqualTo(3);

    assertThat(actual)
        .extracting(StudentCourse::getCourseName)
        .containsExactlyInAnyOrder("Javaコース", "AWSフルコース", "AIエンジニア育成コース");

    assertThat(actual)
        .extracting(StudentCourse::getStudentId)
        .containsOnly(1);
  }

  @Test
  void 存在しない受講生IDでコースを検索すると空の一覧が返ること() {
    List<StudentCourse> actual = sut.searchStudentCourseList(999);

    assertThat(actual).isEmpty();
  }

  @Test
  void 受講生の登録がおこなえること() {
    Student student = createValidStudent();

    sut.registerStudent(student);

    List<Student> actual = sut.search();

    assertThat(actual.size()).isEqualTo(17);
  }

  @Test
  void 受講生の情報を更新できること() {
    Student student = sut.searchStudent(1);
    student.setNickname("たろさん");
    student.setArea("兵庫県");

    sut.updateStudent(student);

    Student actual = sut.searchStudent(1);

    assertThat(actual.getNickname()).isEqualTo("たろさん");
    assertThat(actual.getArea()).isEqualTo("兵庫県");
  }

  @Test
  void 受講生のコース情報を更新できること() {
    List<StudentCourse> studentCourseList = sut.searchStudentCourseList(21);
    StudentCourse studentCourse = studentCourseList.get(0);
    studentCourse.setCourseName("Webマーケティングコース");

    sut.updateStudentCourse(studentCourse);

    List<StudentCourse> actual = sut.searchStudentCourseList(21);

    assertThat(actual.get(0).getCourseName()).isEqualTo("Webマーケティングコース");
  }

  @Test
  void 特定の受講生を論理削除できること() {
    Student student = sut.searchStudent(1);
    student.setIsDeleted(true);

    sut.updateStudent(student);

    Student actual = sut.searchStudent(1);

    assertThat(actual.getIsDeleted()).isTrue();
  }

  @Test
  void 受講生のコースが登録されること() {
    StudentCourse studentCourse = new StudentCourse();
    studentCourse.setCourseName("AIエンジニア育成コース");
    studentCourse.setStudentId(21);

    sut.registerStudentCourse(studentCourse);

    List<StudentCourse> actual = sut.searchStudentCourseList(21);

    assertThat(actual)
        .extracting(StudentCourse::getCourseName)
        .containsExactlyInAnyOrder("Javaコース", "AIエンジニア育成コース");

    assertThat(actual)
        .extracting(StudentCourse::getStudentId)
        .containsOnly(21);
  }

  private Student createValidStudent() {
    Student student = new Student();
    student.setName("岡本太郎");
    student.setKanaName("オカモトタロウ");
    student.setNickname("オカモッチャン");
    student.setEmail("okamoto_taro@example.com");
    student.setArea("栃木県");
    student.setAge(63);
    student.setSex("男性");
    student.setRemark("");
    student.setIsDeleted(false);
    return student;
  }

  @Test
  void 申込状況の全件検索が行えること() {
    List<StudentCourseStatus> actual = sut.searchAllStudentCourseStatusList();

    assertThat(actual).hasSize(23);
  }

  @Test
  void 受講生IDに紐づく申込状況の検索が行えること() {
    List<StudentCourseStatus> actual = sut.searchStudentCourseStatusList(1);

    assertThat(actual)
        .extracting(StudentCourseStatus::getStudentCourseId, StudentCourseStatus::getStatus)
        .containsExactlyInAnyOrder(
            tuple(1, ApplicationStatus.COMPLETED),
            tuple(2, ApplicationStatus.IN_PROGRESS),
            tuple(3, ApplicationStatus.CONFIRMED));
  }

  @Test
  void 存在しない受講生IDで申込状況を検索すると空のリストが返ること() {
    List<StudentCourseStatus> actual = sut.searchStudentCourseStatusList(999);

    assertThat(actual).isEmpty();
  }

  @Test
  void 申込状況の登録が行えること() {
    StudentCourse studentCourse = new StudentCourse();
    studentCourse.setStudentId(2);
    studentCourse.setCourseName("AWSフルコース");
    sut.registerStudentCourse(studentCourse);

    StudentCourseStatus studentCourseStatus = new StudentCourseStatus();
    studentCourseStatus.setStudentCourseId(studentCourse.getId());
    studentCourseStatus.setStatus(ApplicationStatus.TEMPORARY);

    sut.registerStudentCourseStatus(studentCourseStatus);

    assertThat(studentCourseStatus.getId()).isEqualTo(124);
    assertThat(sut.searchStudentCourseStatusList(2))
        .extracting(StudentCourseStatus::getStudentCourseId, StudentCourseStatus::getStatus)
        .contains(tuple(studentCourse.getId(), ApplicationStatus.TEMPORARY));
  }

  @Test
  void 同じコースに申込状況を2つ登録しようとするとエラーになること() {
    StudentCourseStatus studentCourseStatus = new StudentCourseStatus();
    studentCourseStatus.setStudentCourseId(1);
    studentCourseStatus.setStatus(ApplicationStatus.TEMPORARY);

    assertThatThrownBy(() -> sut.registerStudentCourseStatus(studentCourseStatus))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  void 受講生IDとコースIDを指定して申込状況を検索できること() {
    StudentCourseStatus actual = sut.searchStudentCourseStatus(1, 1);

    assertThat(actual.getStudentCourseId()).isEqualTo(1);
    assertThat(actual.getStatus()).isEqualTo(ApplicationStatus.COMPLETED);
  }

  @Test
  void 別の受講生のコースを指定して申込状況を検索するとnullが返ること() {
    StudentCourseStatus actual = sut.searchStudentCourseStatus(1, 4);

    assertThat(actual).isNull();
  }

  @Test
  void 存在しないコースIDで申込状況を検索するとnullが返ること() {
    StudentCourseStatus actual = sut.searchStudentCourseStatus(1, 999);

    assertThat(actual).isNull();
  }

  @Test
  void 申込状況を更新できること() {
    StudentCourseStatus studentCourseStatus = sut.searchStudentCourseStatus(1, 3);
    studentCourseStatus.setStatus(ApplicationStatus.IN_PROGRESS);

    sut.updateStudentCourseStatus(studentCourseStatus);

    StudentCourseStatus actual = sut.searchStudentCourseStatus(1, 3);
    assertThat(actual.getStatus()).isEqualTo(ApplicationStatus.IN_PROGRESS);
    assertThat(actual.getStudentCourseId()).isEqualTo(3);
    assertThat(sut.searchStudentCourseStatus(1, 1).getStatus())
        .isEqualTo(ApplicationStatus.COMPLETED);
  }

  @Test
  void 申込状況とコースを削除でき_他のコースは残ること() {
    sut.deleteStudentCourseStatus(3);
    sut.deleteStudentCourse(3);

    assertThat(sut.searchStudentCourseStatus(1, 3)).isNull();
    assertThat(sut.searchStudentCourseList(1))
        .extracting(StudentCourse::getId)
        .containsExactly(1, 2);
    assertThat(sut.searchStudentCourseStatusList(1))
        .extracting(StudentCourseStatus::getStudentCourseId)
        .containsExactly(1, 2);
    assertThat(sut.searchAllStudentCoursesList().size()).isEqualTo(22);
    assertThat(sut.searchAllStudentCourseStatusList().size()).isEqualTo(22);
  }

  @Test
  void 申込状況を残したままコースを削除しようとするとエラーになること() {
    assertThatThrownBy(() -> sut.deleteStudentCourse(3))
        .isInstanceOf(DataIntegrityViolationException.class);
  }
}
