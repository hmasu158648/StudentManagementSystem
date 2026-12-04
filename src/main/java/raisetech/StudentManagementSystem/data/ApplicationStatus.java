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
 *
 * <p>【宣言順が大事な理由】定数を書いた順番（TEMPORARY → CONFIRMED → IN_PROGRESS → COMPLETED）が、そのまま「進み具合」になります。
 * canChangeToメソッドは、この順番を比べて「前に戻っていないか」を調べています。
 * そのため、定数の順番を入れ替えると、変更のルールが変わってしまいます。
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
   * 状態の進み具合は、定数を宣言した順番で決まります。
   * 同じ状態のまま、または先の状態への変更は可能です（途中を飛ばしてもよい）。
   * 前の状態へ戻す変更はできません。
   *
   * @param next 変更後の状態
   * @return 変更できる場合はtrue、できない場合はfalse
   */
  // 【考え方】4つの状態には、書いた順に 0, 1, 2, 3 の背番号がついていると考える
  //   （TEMPORARY=0, CONFIRMED=1, IN_PROGRESS=2, COMPLETED=3）
  //   変更後の背番号が、今の背番号と同じか大きければ「前に戻っていない」ので、変更してよい
  //   例：CONFIRMED(1) → COMPLETED(3) は OK、CONFIRMED(1) → TEMPORARY(0) は NG
  public boolean canChangeTo(ApplicationStatus next) {
    // compareTo：enumに最初から用意されている、背番号（宣言順）を比べるメソッド
    // 「next の背番号 − 自分の背番号」を返すので、0以上なら同じか先に進んでいる（true）、
    // マイナスなら前に戻っている（false）
    return next.compareTo(this) >= 0;
  }
}