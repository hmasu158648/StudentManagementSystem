package raisetech.StudentManagementSystem.data;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 受講生コースの申込状況を表すクラスです。
 * データベースのstudents_courses_statusテーブルの1行に対応します。
 * 受講生コース1つに対して、申込状況は必ず1つだけ紐づきます（1:1の関係）。
 */
// @Schema：Swagger UI（API仕様書の画面）に表示する、このクラスの説明（処理の動きには影響しない）
@Schema(description = "申込状況")
// @Data：Lombokが、getter・setter・toString・equals・hashCodeを自動で作ってくれる
@Data
// @JsonPropertyOrder：JSONにしてレスポンスで返すときの、項目の並び順を指定する
@JsonPropertyOrder({"id", "studentCourseId", "status"})
public class StudentCourseStatus {

  // 申込状況を区別するためのID（データベースが自動で採番する。id列）
  @Schema(description = "申込状況ID（データベースが自動採番）", example = "1")
  private Integer id;

  // この申込状況が紐づく受講生コースのID（students_coursesテーブルのidと同じ値。student_course_id列）
  @Schema(description = "受講生コースID（students_coursesテーブルのid）", example = "1")
  private Integer studentCourseId;

  // 申込状況（status列）。DBには定数名（TEMPORARYなど）が文字列で保存される
  // MyBatisが、DBの文字列とApplicationStatusの定数を自動で変換してくれる
  @Schema(description = "申込状況", example = "TEMPORARY")
  private ApplicationStatus status;
}