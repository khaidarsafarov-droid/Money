import { FinanceCard } from "@/components/cards/FinanceCard";
import type { FinancialItem } from "@/types/finance";

export interface DashboardPreviewListProps {
  title: string;
  items: FinancialItem[];
  hideAmounts: boolean;
  onOpen: () => void;
  onOpenGoal?: (item: FinancialItem) => void;
  onAddPayment: (item: FinancialItem, prefillCents?: number) => void;
  onGoalTransfer: (item: FinancialItem) => void;
  onGoalExpense: (item: FinancialItem) => void;
  onDelete: (item: FinancialItem) => void;
}

export function DashboardPreviewList({
  title,
  items,
  hideAmounts,
  onOpen,
  onOpenGoal,
  onAddPayment,
  onGoalTransfer,
  onGoalExpense,
  onDelete,
}: DashboardPreviewListProps) {
  return (
    <section className="space-y-3">
      <button
        type="button"
        onClick={onOpen}
        className="inline-flex min-h-12 items-center rounded-full bg-surface-container-lowest px-4 text-base font-semibold text-on-surface focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
      >
        {title}
      </button>
      <div className="grid gap-3">
        {items.map((item) => (
          <FinanceCard
            key={item.id}
            item={item}
            hideAmounts={hideAmounts}
            onAddPayment={onAddPayment}
            onOpenGoal={onOpenGoal}
            onGoalTransfer={onGoalTransfer}
            onGoalExpense={() => onGoalExpense(item)}
            onDelete={onDelete}
          />
        ))}
      </div>
    </section>
  );
}
