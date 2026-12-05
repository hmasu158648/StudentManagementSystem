package raisetech.StudentManagementSystem.data;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 受講生コースの申込状況を表すクラスです。
 * データベースのstudents_courses_statusテーブルの1行に対応します。
 * 受講生コース1つに対して、申込状況は必ず1つだけ紐づきます（1:1の関係）。
 */
@Schema(description = "申込状況")
@Data
@JsonPropertyOrder({"id", "studentCourseId", "status"})
public class StudentCourseStatus {

  @Schema(description = "申込状況ID（データベースが自動採番）", example = "1")
  private Integer id;

  @Schema(description = "受講生コースID（students_coursesテーブルのid）", example = "1")
  private Integer studentCourseId;

  @Schema(description = "申込状況", example = "TEMPORARY")
  private ApplicationStatus status;
}
