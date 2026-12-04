package raisetech.StudentManagementSystem.domain;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import raisetech.StudentManagementSystem.data.Student;
import raisetech.StudentManagementSystem.data.StudentCourse;
import raisetech.StudentManagementSystem.data.StudentCourseStatus;

/**
 * 受講生詳細（受講生1人分の情報と、その受講生が受講するコース情報の一覧、申込状況の一覧）をまとめたドメインオブジェクトです。
 * データベースの1つのテーブルに対応するのではなく、画面やAPI（JSON）でやり取りするために
 * 「受講生」と「そのコース一覧」を1セットにしたものです。
 */
@Schema(description = "受講生詳細")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class StudentDetail {

  @Schema(description = "受講生の基本情報")
  @Valid
  private Student student;

  @Schema(description = "受講生が受講するコース情報の一覧")
  @Valid
  private List<StudentCourse> studentCourseList;

  @Schema(description = "各コースの申込状況の一覧")
  private List<StudentCourseStatus> studentCourseStatusList;
}
