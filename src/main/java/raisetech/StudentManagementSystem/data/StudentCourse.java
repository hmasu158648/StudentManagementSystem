package raisetech.StudentManagementSystem.data;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 受講生コース情報（1人の受講生が受講する1つのコース）を表すクラスです。
 * データベースのstudents_coursesテーブルの1行に対応します。
 * 受講生1人に対して、コースは複数持てます（studentIdで受講生と結びつきます）。
 */
@Schema(description = "受講生コース情報")
@Data
@JsonPropertyOrder({"id", "studentId", "courseName", "courseStartAt", "courseEndAt"})
public class StudentCourse {

  @Schema(description = "コースID（データベースが自動採番）", example = "1")
  private Integer id;

  @Schema(description = "受講生ID（studentsテーブルのid）", example = "1")
  private Integer studentId;

  @Schema(description = "コース名", example = "Javaコース")
  @NotBlank
  @Size(max = 50)
  private String courseName;

  @Schema(description = "コース開始日時（登録時に自動でセット）", example = "2026-11-12T10:00:00")
  private LocalDateTime courseStartAt;

  @Schema(description = "コース終了日時（登録時に開始日時の1年後を自動でセット）", example = "2027-11-12T10:00:00")
  private LocalDateTime courseEndAt;
}
