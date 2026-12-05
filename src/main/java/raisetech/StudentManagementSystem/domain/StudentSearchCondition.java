package raisetech.StudentManagementSystem.domain;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import lombok.Data;
import lombok.NoArgsConstructor;
import raisetech.StudentManagementSystem.data.ApplicationStatus;

/**
 * 受講生一覧を検索するときの条件です。URLのクエリパラメータで受け取ります。
 * 例：GET /studentList?name=山田&minAge=20
 * 指定しなかった条件（nullまたは空文字）は、絞り込みに使いません。
 * 複数の条件を指定した場合は、すべてに当てはまる受講生だけを返します。
 */
@Schema(description = "受講生の検索条件")
@Data
@NoArgsConstructor
public class StudentSearchCondition {

  @Schema(description = "名前（部分一致）", example = "山田")
  private String name;

  @Schema(description = "カナ名（部分一致）", example = "ヤマダ")
  private String kanaName;

  @Schema(description = "地域（完全一致）", example = "大阪府")
  private String area;

  @Schema(description = "性別（完全一致）", example = "男性")
  private String sex;

  @Schema(description = "年齢の下限（この年齢以上）", example = "20")
  @Min(0)
  private Integer minAge;

  @Schema(description = "年齢の上限（この年齢以下）", example = "30")
  @Min(0)
  private Integer maxAge;

  @Schema(description = "コース名（部分一致）。申込状況と両方指定した場合は、同じコースで両方を満たす受講生を探す", example = "Java")
  private String courseName;

  @Schema(description = "申込状況（TEMPORARY・CONFIRMED・IN_PROGRESS・COMPLETED）", example = "IN_PROGRESS")
  private ApplicationStatus status;
}
