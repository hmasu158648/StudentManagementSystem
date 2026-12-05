package raisetech.StudentManagementSystem.data;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 受講生コースの申込状況（4つの状態）を表す列挙型です。
 * データベースのstudents_courses_statusテーブルのstatus列には、この定数名（TEMPORARYなど）が文字列で保存されます。
 */
@Schema(description = "申込状況")
@Getter
@RequiredArgsConstructor
public enum ApplicationStatus {

  TEMPORARY("仮申込"),
  CONFIRMED("本申込"),
  IN_PROGRESS("受講中"),
  COMPLETED("受講終了");

  private final String label;

  /**
   * この状態から、指定した状態へ変更できるかを判定します。
   * 状態の進み具合は、定数を宣言した順番で決まります。
   * 同じ状態のまま、または先の状態への変更は可能です（途中を飛ばしてもよい）。
   * 前の状態へ戻す変更はできません。
   *
   * @param next 変更後の状態
   * @return 変更できる場合はtrue、できない場合はfalse
   */
  public boolean canChangeTo(ApplicationStatus next) {
    return next.compareTo(this) >= 0;
  }
}
