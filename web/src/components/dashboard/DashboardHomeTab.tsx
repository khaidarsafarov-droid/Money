import { HandCoins, Inbox, PiggyBank, Target } from "lucide-react";
import { DashboardPreviewList } from "@/components/dashboard/DashboardPreviewList";
import { EmptyState } from "@/components/ui/EmptyState";
import { ScoreRing } from "@/components/ui/ScoreRing";
import { StatCard } from "@/components/ui/StatCard";
import type { FinancialItem } from "@/types/finance";

export interface DashboardHomeTabProps {
  debtRemainingCents: number;
  totalAccumulatedCents: number;
  totalRemainingToGoalCents: number;
  score: number;
  ringCaption: string;
  showAutopilotAction: boolean;
  homeGoals: FinancialItem[];
  homeDebts: FinancialItem[];
  hideAmounts: boolean;
  formatAmount: (cents: number) => string;
  onApplyAutopilot: () => void;
  onOpenGoalsTab: () => void;
  onOpenDebtsTab: () => void;
  onOpenGoal: (item: FinancialItem) => void;
  onAddPayment: (item: FinancialItem, prefillCents?: number) => void;
  onGoalTransfer: (item: FinancialItem) => void;
  onGoalExpense: (item: FinancialItem) => void;
  onDelete: (item: FinancialItem) => void;
}

export function DashboardHomeTab({
  debtRemainingCents,
  totalAccumulatedCents,
  totalRemainingToGoalCents,
  score,
  ringCaption,
  showAutopilotAction,
  homeGoals,
  homeDebts,
  hideAmounts,
  formatAmount,
  onApplyAutopilot,
  onOpenGoalsTab,
  onOpenDebtsTab,
  onOpenGoal,
  onAddPayment,
  onGoalTransfer,
  onGoalExpense,
  onDelete,
}: DashboardHomeTabProps) {
  return (
    <>
      <section className="space-y-3">
        <h2 className="text-base font-semibold">Сводка</h2>
        <div className="grid grid-cols-2 gap-3">
          <StatCard
            label="Я должен"
            value={formatAmount(debtRemainingCents)}
            icon={HandCoins}
            tone="peach"
          />
          <StatCard
            label="Накоплено"
            value={formatAmount(totalAccumulatedCents)}
            icon={PiggyBank}
            tone="lilac"
          />
          <StatCard
            label="До целей"
            value={formatAmount(totalRemainingToGoalCents)}
            icon={Target}
            tone="sand"
          />
        </div>
      </section>

      <ScoreRing value={score} label="Прогресс" caption={ringCaption} />

      {showAutopilotAction ? (
        <button type="button" onClick={onApplyAutopilot} className="pill-btn-primary w-full">
          Внести сейчас
        </button>
      ) : null}

      {homeGoals.length === 0 && homeDebts.length === 0 ? (
        <EmptyState icon={Inbox} title="Пока пусто" />
      ) : null}

      {homeGoals.length > 0 ? (
        <DashboardPreviewList
          title="Цели"
          items={homeGoals}
          hideAmounts={hideAmounts}
          onOpen={onOpenGoalsTab}
          onOpenGoal={onOpenGoal}
          onAddPayment={onAddPayment}
          onGoalTransfer={onGoalTransfer}
          onGoalExpense={onGoalExpense}
          onDelete={onDelete}
        />
      ) : null}

      {homeDebts.length > 0 ? (
        <DashboardPreviewList
          title="Долги"
          items={homeDebts}
          hideAmounts={hideAmounts}
          onOpen={onOpenDebtsTab}
          onAddPayment={onAddPayment}
          onGoalTransfer={onGoalTransfer}
          onGoalExpense={onGoalExpense}
          onDelete={onDelete}
        />
      ) : null}
    </>
  );
}
