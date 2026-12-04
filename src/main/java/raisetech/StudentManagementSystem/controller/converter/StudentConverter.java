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
 *
 * <p>【たとえ話】
 * 先生が「生徒名簿」と「習いごと一覧表」を別々に持っているとします。
 * このクラスは、それを見ながら「この生徒は、この習いごとをしているよ」と、生徒ごとにまとめ直す係です。
 *
 * <p>今は「受講生＋コース＋申込状況 → 受講生詳細」へまとめる向きだけで、
 * 受講生詳細をバラバラに分ける逆向きの変換はありません。
 * Springが管理する部品なので、Service（作業をする人）から使われます。
 */
// @Component：「Springが管理する部品だよ」という目印。
// これがあるので、Serviceを作るときにSpringが自動でこのクラスを渡してくれる
@Component
public class StudentConverter {

  /**
   * 受講生の一覧・コースの一覧・申込状況の一覧（3つ）から、受講生ごとの詳細（受講生＋その人のコース＋申込状況）を作ります。
   * 受講生のidと、コースに書かれた受講生idが同じものを、その受講生のコースとして結びつけます。
   * （学籍番号が同じなら同じ人のもの、という考え方です）
   * 申込状況は、コースID（申込状況のstudentCourseId）が、その受講生のコースのidに含まれるものを、その受講生の申込状況として結びつけます。
   * （「このコースは申込済み？ 受講中？」という札を、コースの持ち主ごとに配り分けるイメージです）
   *
   * <p>受講生が1人もいなければ、空っぽのリストが返ります。
   * また、コースや申込状況を持たない受講生は、空っぽのリストを持った受講生詳細になります。
   *
   * @param studentList             受講生の一覧
   * @param studentCourseList       コースの一覧（全員分が混ざっている）
   * @param studentCourseStatusList 申込状況の一覧（全員分が混ざっている）
   * @return 受講生ごとに、コースと申込状況をまとめた、受講生詳細の一覧
   */
  public List<StudentDetail> convertStudentDetails(List<Student> studentList,
      List<StudentCourse> studentCourseList, List<StudentCourseStatus> studentCourseStatusList) {
    // 完成した受講生詳細を入れていく、空っぽの箱（リスト）を用意する
    List<StudentDetail> studentDetails = new ArrayList<>();
    // 受講生を1人ずつ取り出して、同じ作業をくり返す（forEach＝「全員に順番に」という意味）
    studentList.forEach(student -> {
      // この受講生用の、新しい受講生詳細を作り、受講生本人をセットする
      StudentDetail studentDetail = new StudentDetail();
      studentDetail.setStudent(student);

      // 全員分のコースの中から、この受講生のコースだけを選び出す
      // （filter＝条件に合うものだけ残す。コースに書かれた受講生idが、この受講生のidと同じなら残す）
      // （Integerどうしの「同じ数か」の比べ方は、==ではなく equals を使う。==だと、値が同じでも違うと判定されることがあるため）
      List<StudentCourse> convertStudentCourseList = studentCourseList.stream()
          .filter(studentCourse -> studentCourse.getStudentId().equals(student.getId()))
          .toList();
      // 選び出したコースを、受講生詳細に入れる
      studentDetail.setStudentCourseList(convertStudentCourseList);

      // 申込状況には「受講生id」がなく「コースid」だけが書かれている。
      // そのため、先にこの人のコースidを集めておき、それを手がかりに申込状況を選び出す。
      // ①この受講生のコースのidだけを、リストにまとめる
      // （map＝1つ1つを別のものに取りかえる。ここではコースから、コースのidだけを取り出す）
      List<Integer> courseIdList = convertStudentCourseList.stream()
          .map(studentCourse -> studentCourse.getId())
          .toList();
      // ②全員分の申込状況の中から、「紐づくコースidが、この受講生のコースidに含まれるもの」だけを選び出す
      List<StudentCourseStatus> convertStudentCourseStatusList = studentCourseStatusList.stream()
          .filter(status -> courseIdList.contains(status.getStudentCourseId()))
          .toList();
      // ③選び出したこの人の申込状況を、入れ物に入れる
      studentDetail.setStudentCourseStatusList(convertStudentCourseStatusList);

      // 完成した受講生詳細（受講生＋コース＋申込状況）を、箱に追加する
      studentDetails.add(studentDetail);
    });
    // 全員ぶんが入った箱を返す
    return studentDetails;
  }
}
