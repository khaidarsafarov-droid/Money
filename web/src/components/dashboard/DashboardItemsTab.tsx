import { AnimatePresence } from "framer-motion";
import { HandCoins, Inbox, Search, Target } from "lucide-react";
import { FinanceCard } from "@/components/cards/FinanceCard";
import { GoalSectionSummary } from "@/components/cards/GoalSectionSummary";
import { EmptyState } from "@/components/ui/EmptyState";
import { StatusFilterTabs } from "@/components/ui/StatusFilterTabs";
import { AppIcon } from "@/components/ui/SurfaceCard";
import type { FinancialItem, StatusFilter } from "@/types/finance";

export interface DashboardItemsTabProps {
  tab: "goals" | "debts";
  listedItems: FinancialItem[];
  selectedRecord: FinancialItem | null;
  recordQuery: string;
  recordQueryNormalized: string;
  statusFilter: StatusFilter;
  hideAmounts: boolean;
  onRecordQueryChange: (value: string) => void;
  onStatusFilterChange: (value: StatusFilter) => void;
  onSelectRecord: (id: string) => void;
  onOpenAddGoal: () => void;
  onOpenAddDebt: () => void;
  onAddPayment: (item: FinancialItem, prefillCents?: number) => void;
  onAddAdvance: (itemId: string, amountCents: number, givenAt: string, note: string) => void;
  onRecordPayment: (itemId: string, amountCents: number, paidAt: string) => void;
  onOpenGoal: (item: FinancialItem) => void;
  onGoalTransfer: (item: FinancialItem) => void;
  onGoalExpense: (item: FinancialItem) => void;
  onDelete: (item: FinancialItem) => void;
}

export function DashboardItemsTab({
  tab,
  listedItems,
  selectedRecord,
  recordQuery,
  recordQueryNormalized,
  statusFilter,
  hideAmounts,
  onRecordQueryChange,
  onStatusFilterChange,
  onSelectRecord,
  onOpenAddGoal,
  onOpenAddDebt,
  onAddPayment,
  onAddAdvance,
  onRecordPayment,
  onOpenGoal,
  onGoalTransfer,
  onGoalExpense,
  onDelete,
}: DashboardItemsTabProps) {
  return (
    <section className="space-y-4">
      <div className="space-y-3">
        <h2 className="text-base font-semibold">
          {tab === "goals" ? "Цели" : "Долги"} ({listedItems.length})
        </h2>
        <label className="block space-y-1.5">
          <span className="flex min-h-12 items-center gap-2 rounded-full bg-surface-container-lowest px-4 shadow-[0_8px_20px_rgb(15_110_92_/_0.06)]">
            <AppIcon icon={Search} size={16} />
            <input
              name="q"
              type="search"
              autoComplete="off"
              aria-label="Поиск"
              value={recordQuery}
              onChange={(event) => onRecordQueryChange(event.target.value)}
              placeholder="Поиск"
              aria-describedby={recordQueryNormalized && listedItems.length === 0 ? "search-empty" : undefined}
              className="w-full bg-transparent py-3 text-sm text-on-surface placeholder:text-on-surface-variant focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
            />
          </span>
        </label>
        <StatusFilterTabs value={statusFilter} onChange={onStatusFilterChange} />
      </div>

      {tab === "goals" ? (
        <GoalSectionSummary items={listedItems} hideAmounts={hideAmounts} />
      ) : null}

      {listedItems.length === 0 ? (
        <div id={recordQueryNormalized ? "search-empty" : undefined}>
          <EmptyState
            icon={Inbox}
            title={recordQueryNormalized ? "Ничего не найдено" : "Пока пусто"}
            description={recordQueryNormalized ? "Другой запрос" : undefined}
            action={
              !recordQueryNormalized && statusFilter !== "completed" ? (
                tab === "goals" ? (
                  <button
                    type="button"
                    onClick={onOpenAddGoal}
                    className="pill-btn-primary inline-flex items-center gap-1.5"
                  >
                    <AppIcon icon={Target} size={14} className="text-on-primary" />
                    Новая цель
                  </button>
                ) : (
                  <button
                    type="button"
                    onClick={onOpenAddDebt}
                    className="pill-btn-secondary inline-flex items-center gap-1.5"
                  >
                    <AppIcon icon={HandCoins} size={14} />
                    Новый долг
                  </button>
                )
              ) : undefined
            }
          />
        </div>
      ) : (
        <>
          <div className="grid gap-3 min-[600px]:hidden">
            <AnimatePresence mode="popLayout">
              {listedItems.map((item) => (
                <FinanceCard
                  key={item.id}
                  item={item}
                  hideAmounts={hideAmounts}
                  onAddPayment={onAddPayment}
                  onAddAdvance={(amountCents, givenAt, note) =>
                    onAddAdvance(item.id, amountCents, givenAt, note)
                  }
                  onRecordPayment={(amountCents, paidAt) =>
                    onRecordPayment(item.id, amountCents, paidAt)
                  }
                  showHistory={item.type === "DEBT"}
                  onOpenGoal={onOpenGoal}
                  onGoalTransfer={onGoalTransfer}
                  onGoalExpense={() => onGoalExpense(item)}
                  onDelete={onDelete}
                />
              ))}
            </AnimatePresence>
          </div>
          <div className="hidden gap-6 min-[600px]:grid min-[600px]:grid-cols-[minmax(220px,280px)_minmax(0,1fr)]">
            <ul className="space-y-2">
              {listedItems.map((item) => {
                const selected = selectedRecord?.id === item.id;
                return (
                  <li key={item.id}>
                    <button
                      type="button"
                      onClick={() => onSelectRecord(item.id)}
                      aria-current={selected ? "true" : undefined}
                      className={`flex min-h-12 w-full items-center rounded-2xl px-4 text-left text-sm font-medium focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary ${
                        selected
                          ? "bg-primary-container text-on-primary-container"
                          : "bg-surface-container-lowest text-on-surface"
                      }`}
                    >
                      {item.name}
                    </button>
                  </li>
                );
              })}
            </ul>
            {selectedRecord ? (
              <FinanceCard
                key={selectedRecord.id}
                item={selectedRecord}
                hideAmounts={hideAmounts}
                onAddPayment={onAddPayment}
                showHistory={selectedRecord.type === "DEBT"}
                onAddAdvance={(amountCents, givenAt, note) =>
                  onAddAdvance(selectedRecord.id, amountCents, givenAt, note)
                }
                onRecordPayment={(amountCents, paidAt) =>
                  onRecordPayment(selectedRecord.id, amountCents, paidAt)
                }
                onOpenGoal={onOpenGoal}
                onGoalTransfer={onGoalTransfer}
                onGoalExpense={() => onGoalExpense(selectedRecord)}
                onDelete={onDelete}
              />
            ) : null}
          </div>
        </>
      )}
    </section>
  );
}
