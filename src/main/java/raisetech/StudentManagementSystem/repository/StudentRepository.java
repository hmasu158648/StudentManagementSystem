package raisetech.StudentManagementSystem.repository;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import raisetech.StudentManagementSystem.data.Student;
import raisetech.StudentManagementSystem.data.StudentCourse;
import raisetech.StudentManagementSystem.data.StudentCourseStatus;
import raisetech.StudentManagementSystem.domain.StudentSearchCondition;

/**
 * 受講生情報および受講生コース情報を扱うリポジトリです。
 * MyBatisのマッパーとして、studentsテーブル、students_coursesテーブル、students_courses_statusテーブルへのSQLを実行します。
 * SQLはXMLファイル(resources/mapper/studentRepository.xml)に書かれており、
 * XMLの各SQLのid・#{...}の名前は、このインターフェースのメソッド名・引数（のフィールド）名と一致させる必要があります。
 */
@Mapper
public interface StudentRepository {

  /**
   * 条件に当てはまる受講生を検索します（論理削除済みの受講生も含みます）。
   * 指定しなかった条件は使わないので、条件がすべて空なら全件を返します。
   * 結果は、受講生ID（id）の小さい順に並びます。
   *
   * @param condition 検索条件
   * @return 条件に当てはまる受講生の一覧（受講生ID順）
   */
  List<Student> search(StudentSearchCondition condition);

  /**
   * 受講生をidで1人だけ検索します。
   *
   * @param id 受講生ID
   * @return 該当する受講生（存在しない場合はnull）
   */
  Student searchStudent(Integer id);

  /**
   * 受講生コース情報の全件検索を行います。
   * 結果は、コースID（id）の小さい順に並びます。
   *
   * @return 受講生コース情報一覧（全件。コースID順）
   */
  List<StudentCourse> searchAllStudentCoursesList();

  /**
   * 受講生IDに紐づく受講生コース情報を検索します。
   * 結果は、コースID（id）の小さい順に並びます。
   *
   * @param studentId 受講生ID
   * @return 該当する受講生コース情報一覧（コースID順）
   */
  List<StudentCourse> searchStudentCourseList(Integer studentId);

  /**
   * 受講生を新規登録します。
   * 採番されたidは引数のstudentに設定されます。
   *
   * @param student 登録する受講生
   */
  void registerStudent(Student student);

  /**
   * 受講生コース情報を新規登録します。
   * コース開始日時・終了日時は引数の値をそのまま登録し、採番されたidは引数に設定されます。
   *
   * @param studentCourse 登録する受講生コース情報
   */
  void registerStudentCourse(StudentCourse studentCourse);

  /**
   * 受講生情報を更新します。
   * 削除フラグ(is_deleted)も更新対象のため、論理削除にも利用できます。
   * 削除フラグがnullの場合は、今の値を変えません。
   *
   * @param student 更新する受講生（idで更新対象を特定）
   */
  void updateStudent(Student student);

  /**
   * 受講生コース情報のコース名を更新します。
   *
   * @param studentCourse 更新する受講生コース情報（idで更新対象を特定）
   */
  void updateStudentCourse(StudentCourse studentCourse);

  /**
   * 申込状況を全件検索します。
   * 結果は、コースID（student_course_id）の小さい順に並び、コース一覧と同じ順になります。
   *
   * @return 申込状況一覧（全件。コースID順）
   */
  List<StudentCourseStatus> searchAllStudentCourseStatusList();

  /**
   * 受講生IDに紐づく申込状況を検索します。
   * 結果は、コースID（student_course_id）の小さい順に並び、コース一覧と同じ順になります。
   *
   * @param studentId 受講生ID
   * @return その受講生が持つコースの申込状況一覧（コースID順）
   */
  List<StudentCourseStatus> searchStudentCourseStatusList(Integer studentId);

  /**
   * 申込状況を新規登録します。
   * 採番されたidは引数に設定されます。
   *
   * @param studentCourseStatus 登録する申込状況
   */
  void registerStudentCourseStatus(StudentCourseStatus studentCourseStatus);

  /**
   * 受講生IDとコースIDを指定して、申込状況を1件検索します。
   * 持ち主の確認は、XML側でstudents_coursesテーブルとJOINして、コースの受講生IDを調べることで行います。
   * そのコースが指定した受講生のものでない場合や、存在しない場合は、nullを返します（例外は投げません）。
   *
   * @param studentId       受講生ID
   * @param studentCourseId コースID（students_coursesテーブルのid）
   * @return 該当する申込状況（見つからない場合はnull）
   */
  StudentCourseStatus searchStudentCourseStatus(@Param("studentId") Integer studentId,
      @Param("studentCourseId") Integer studentCourseId);

  /**
   * 申込状況を更新します。更新するのは状態（status）だけです。
   * 前の状態へ戻してよいかの確認はしません（その確認はServiceで行います）。
   *
   * @param studentCourseStatus 更新する申込状況（idで更新対象を特定）
   */
  void updateStudentCourseStatus(StudentCourseStatus studentCourseStatus);

  /**
   * 指定したコースの申込状況を削除します。
   * コースは申込状況から参照されているため、コースより先に削除する必要があります。
   *
   * @param studentCourseId コースID（students_coursesテーブルのid）
   */
  void deleteStudentCourseStatus(Integer studentCourseId);

  /**
   * 受講生コース情報を削除します（物理削除）。
   * 持ち主の確認はしません（その確認はServiceで行います）。
   *
   * @param id コースID
   */
  void deleteStudentCourse(Integer id);
}
