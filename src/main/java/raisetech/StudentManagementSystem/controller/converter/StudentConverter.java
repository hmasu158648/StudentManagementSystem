package raisetech.StudentManagementSystem.controller.converter;

import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;
import raisetech.StudentManagementSystem.data.Student;
import raisetech.StudentManagementSystem.data.StudentCourse;
import raisetech.StudentManagementSystem.data.StudentCourseStatus;
import raisetech.StudentManagementSystem.domain.StudentDetail;

/**
 * 受講生の一覧・コースの一覧・申込状況の一覧（3つ）を合体させて、「受講生詳細（StudentDetail）の一覧」を作るクラスです。
 */
@Component
public class StudentConverter {

  /**
   * 受講生の一覧・コースの一覧・申込状況の一覧（3つ）から、受講生ごとの詳細（受講生＋その人のコース＋申込状況）を作ります。
   * 受講生のidと、コースに書かれた受講生idが同じものを、その受講生のコースとして結びつけます。
   * 申込状況は、コースID（申込状況のstudentCourseId）が、その受講生のコースのidに含まれるものを、その受講生の申込状況として結びつけます。
   * （「このコースは申込済み？ 受講中？」という札を、コースの持ち主ごとに配り分けるイメージです）
   *
   * @param studentList             受講生の一覧
   * @param studentCourseList       コースの一覧（全員分が混ざっている）
   * @param studentCourseStatusList 申込状況の一覧（全員分が混ざっている）
   * @return 受講生ごとに、コースと申込状況をまとめた、受講生詳細の一覧
   */
  public List<StudentDetail> convertStudentDetails(List<Student> studentList,
      List<StudentCourse> studentCourseList, List<StudentCourseStatus> studentCourseStatusList) {
    List<StudentDetail> studentDetails = new ArrayList<>();
    studentList.forEach(student -> {
      StudentDetail studentDetail = new StudentDetail();
      studentDetail.setStudent(student);

      List<StudentCourse> convertStudentCourseList = studentCourseList.stream()
          .filter(studentCourse -> studentCourse.getStudentId().equals(student.getId()))
          .toList();
      studentDetail.setStudentCourseList(convertStudentCourseList);

      List<Integer> courseIdList = convertStudentCourseList.stream()
          .map(studentCourse -> studentCourse.getId())
          .toList();
      List<StudentCourseStatus> convertStudentCourseStatusList = studentCourseStatusList.stream()
          .filter(status -> courseIdList.contains(status.getStudentCourseId()))
          .toList();
      studentDetail.setStudentCourseStatusList(convertStudentCourseStatusList);

      studentDetails.add(studentDetail);
    });
    return studentDetails;
  }
}
