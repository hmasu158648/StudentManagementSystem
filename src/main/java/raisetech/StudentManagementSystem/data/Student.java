package raisetech.StudentManagementSystem.data;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 受講生（1人分の基本情報）を表すクラスです。
 * データベースのstudentsテーブルの1行に対応します。
 * 各項目に付けた@NotBlank・@Sizeなどは、登録・更新時の入力チェックのルールです
 * （Controllerの@Validで、ルール違反のリクエストを受け付けないようにしています）。
 */
@Schema(description = "受講生情報")
@Data
@JsonPropertyOrder({"id", "name", "kanaName", "nickname", "email", "area", "age", "sex", "remark", "isDeleted"})
public class Student {

  @Schema(description = "受講生ID（データベースが自動採番）", example = "1")
  private Integer id;

  @Schema(description = "氏名", example = "山田 太郎")
  @NotBlank
  @Size(max = 50)
  private String name;

  @Schema(description = "ふりがな（全角カタカナ）", example = "ヤマダ タロウ")
  @NotBlank
  @Size(max = 50)
  @Pattern(regexp = "^[ァ-ヶー　 ]+$")
  private String kanaName;

  @Schema(description = "ニックネーム", example = "タロウ")
  @Size(max = 50)
  private String nickname;

  @Schema(description = "メールアドレス（他の受講生との重複不可）", example = "taro@example.com")
  @NotBlank
  @Size(max = 50)
  @Email
  private String email;

  @Schema(description = "お住まいの地域", example = "兵庫県")
  @Size(max = 50)
  private String area;

  @Schema(description = "年齢（0〜150）", example = "30")
  @Min(0)
  @Max(150)
  private Integer age;

  @Schema(description = "性別", example = "男性")
  @Size(max = 10)
  private String sex;

  @Schema(description = "備考", example = "特になし")
  @Size(max = 255)
  private String remark;

  @Schema(description = "削除フラグ（true＝削除済み、false＝未削除）", example = "false")
  private Boolean isDeleted;
}
