package raisetech.StudentManagementSystem.data;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 受講生コースの申込状況（4つの状態）を表す列挙型です。
 * データベースのstudents_courses_statusテーブルのstatus列には、この定数名（TEMPORARYなど）が文字列で保存されます。
 *
 * <p>【たとえ話】申込状況は、スタンプカードのようなものです。
 * 仮申込 → 本申込 → 受講中 → 受講終了 の順にスタンプが進み、途中を飛ばしてもよいですが、前に戻すことはできません。
 */
@Schema(description = "申込状況")
// @Getter：Lombokが getLabel() を自動で作ってくれる
// @RequiredArgsConstructor：Lombokが、finalのフィールド（label）を受け取るコンストラクタを自動で作ってくれる
@Getter
@RequiredArgsConstructor
public enum ApplicationStatus {

  // 注意：定数を書く順番に意味がある（上から順に状態が進む）。順番を入れ替えないこと
  TEMPORARY("仮申込"),
  CONFIRMED("本申込"),
  IN_PROGRESS("受講中"),
  COMPLETED("受講終了");

  // 画面に表示するための日本語の名前
  private final String label;

  /**
   * この状態から、指定した状態へ変更できるかを判定します。
   * 同じ状態のまま、または先の状態への変更は可能です（途中を飛ばしてもよい）。
   * 前の状態へ戻す変更はできません。
   *
   * @param next 変更後の状態
   * @return 変更できる場合はtrue、できない場合はfalse
   */
  // compareTo：enumの定数を、書いた順番で比べる（後ろにあるほど大きい）
  // next が自分と同じか後ろにあれば 0 以上になる → 変更してよい
  public boolean canChangeTo(ApplicationStatus next) {
    return next.compareTo(this) >= 0;
  }
}