import { HandCoins, Settings, Sparkles, Target } from "lucide-react";
import { useCallback, useState } from "react";
import { personalizedGreeting } from "@money/shared";
import { DashboardHomeTab } from "@/components/dashboard/DashboardHomeTab";
import { DashboardItemsTab } from "@/components/dashboard/DashboardItemsTab";
import { DashboardMoreTab } from "@/components/dashboard/DashboardMoreTab";
import { OnboardingFlow } from "@/components/onboarding/OnboardingFlow";
import { GoalDetailPage } from "@/components/goals/GoalDetailPage";
import { findOpenGoal } from "@/lib/goalDetail";
import { NotesPanel } from "@/components/notes/NotesPanel";
import { AmountModal } from "@/components/modals/AmountModal";
import { ConfirmDeleteModal } from "@/components/modals/ConfirmDeleteModal";
import { DebtFormModal } from "@/components/modals/DebtFormModal";
import { GoalFormModal } from "@/components/modals/GoalFormModal";
import { PaymentModal } from "@/components/modals/PaymentModal";
import { AppSideRail, AppTabBar, type AppTab } from "@/components/ui/AppTabBar";
import { AppIcon } from "@/components/ui/SurfaceCard";
import { useToast } from "@/components/ui/Toast";
import { useUserProfile } from "@/hooks/useUserProfile";
import { useAppPsychology } from "@/hooks/useAppPsychology";
import { useFinanceManager } from "@/hooks/useFinanceManager";
import { usePaymentDeepLink } from "@/hooks/usePaymentDeepLink";
import { formatMoney } from "@/lib/money";
import { remainingAmount, sortItems } from "@/lib/financeEngine";
import type { FinancialItem } from "@/types/finance";

export function DashboardPage() {
  const finance = useFinanceManager();
  const psychology = useAppPsychology();
  const { profile: userProfile } = useUserProfile();
  const { showToast } = useToast();
  const [paymentItem, setPaymentItem] = useState<FinancialItem | null>(null);
  const [paymentPrefillCents, setPaymentPrefillCents] = useState(0);
  const [transferGoal, setTransferGoal] = useState<FinancialItem | null>(null);
  const [expenseGoal, setExpenseGoal] = useState<FinancialItem | null>(null);
  const [showAddGoal, setShowAddGoal] = useState(false);
  const [showAddDebt, setShowAddDebt] = useState(false);
  const [pendingDelete, setPendingDelete] = useState<FinancialItem | null>(null);
  const [tab, setTab] = useState<AppTab>("home");
  const [recordQuery, setRecordQuery] = useState("");
  const [showAdvisor, setShowAdvisor] = useState(false);
  const [selectedRecordId, setSelectedRecordId] = useState<string | null>(null);
  const [openGoalId, setOpenGoalId] = useState<string | null>(null);

  const hideAmounts = psychology.privacy.hideAmounts;
  const money = useCallback(
    (cents: number) => formatMoney(cents, { hidden: hideAmounts }),
    [hideAmounts],
  );

  const activeDebts = finance.state.items.filter(
    (item) => item.type === "DEBT" && item.status !== "COMPLETED" && !item.deleted,
  );
  const homeGoals = finance.state.items.filter(
    (item) => item.type === "GOAL" && item.status !== "COMPLETED" && !item.deleted,
  ).slice(0, 4);
  const homeDebts = sortItems(activeDebts).slice(0, 4);

  const openPayment = useCallback((item: FinancialItem, prefillCents = 0) => {
    setPaymentPrefillCents(prefillCents);
    setPaymentItem(item);
  }, []);

  usePaymentDeepLink(finance.state.items, openPayment);

  const applyAutopilot = useCallback(() => {
    const plan = psychology.planAutopilotPayment(finance.state.items);
    if (!plan) {
      showToast("Не удалось применить микроплатёж", "info");
      return;
    }
    const amountInput = (plan.amountCents / 100).toFixed(2);
    const result = finance.processPayment(plan.debtId, amountInput);
    if (result.ok) {
      showToast("Операция сохранена");
    } else {
      showToast(result.error ?? "Не удалось применить платёж", "info");
    }
  }, [finance, psychology, showToast]);

  if (!userProfile.onboardingCompleted) {
    return <OnboardingFlow />;
  }

  const recordQueryNormalized = recordQuery.trim().toLowerCase();
  const listedItems = finance.visibleItems.filter((item) => {
    const onGoals = tab === "goals" && item.type === "GOAL";
    const onDebts = tab === "debts" && item.type === "DEBT";
    if (!onGoals && !onDebts) return false;
    if (!recordQueryNormalized) return true;
    return item.name.toLowerCase().includes(recordQueryNormalized);
  });
  const goalPool =
    finance.globalFinance.totalAccumulatedCents + finance.globalFinance.totalRemainingToGoalCents;
  const score =
    goalPool > 0
      ? Math.floor((finance.globalFinance.totalAccumulatedCents * 100) / goalPool)
      : 0;
  const selectedRecord =
    listedItems.find((item) => item.id === selectedRecordId) ?? listedItems[0] ?? null;
  const openGoal = findOpenGoal(finance.state.items, openGoalId);
  const openGoalPage = (item: FinancialItem) => {
    setOpenGoalId(item.id);
    setTab("goals");
  };
  const changeTab = (next: AppTab) => {
    setOpenGoalId(null);
    setTab(next);
  };
  const debtRemainingCents = activeDebts.reduce((sum, debt) => sum + remainingAmount(debt), 0);
  const ringCaption = "Цели";

  return (
    <>
    <div className="mx-auto flex min-h-dvh w-full min-[600px]:max-w-[1104px]">
    <AppSideRail
      tab={tab}
      onTabChange={changeTab}
      actions={[
        { label: "Новая цель", icon: Target, onClick: () => { changeTab("goals"); setShowAddGoal(true); } },
        { label: "Новый долг", icon: HandCoins, onClick: () => { changeTab("debts"); setShowAddDebt(true); } },
        { label: "Новая заметка", icon: Sparkles, onClick: () => changeTab("notes") },
      ]}
    />
    <div className="mx-auto min-h-dvh w-full max-w-md px-4 pb-[calc(8rem+env(safe-area-inset-bottom))] pt-6 min-[600px]:max-w-[840px] min-[600px]:pb-10">
      {openGoal ? (
        <GoalDetailPage
          item={openGoal}
          transactions={finance.transactions}
          hideAmounts={hideAmounts}
          onBack={() => setOpenGoalId(null)}
          onTransfer={() => setTransferGoal(openGoal)}
          onExpense={() => setExpenseGoal(openGoal)}
          onDelete={() => setPendingDelete(openGoal)}
        />
      ) : tab === "more" ? (
        <DashboardMoreTab
          showAdvisor={showAdvisor}
          hideAmounts={hideAmounts}
          psychology={psychology}
          items={finance.state.items}
          onBack={() => changeTab("home")}
          onToggleAdvisor={() => setShowAdvisor((value) => !value)}
        />
      ) : (
        <>
          <header className="mb-5 flex items-start justify-between gap-3">
            <div className="min-w-0">
              <h1 className="text-2xl font-semibold tracking-tight text-on-surface">
                {personalizedGreeting(userProfile.displayName, score, "ru")}
              </h1>
            </div>
            <button
              type="button"
              aria-label="Настройки"
              onClick={() => changeTab("more")}
              className="flex size-12 shrink-0 items-center justify-center rounded-full bg-surface-container-lowest shadow-[0_8px_20px_rgb(15_110_92_/_0.08)] focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
            >
              <AppIcon icon={Settings} size={18} className="text-primary" />
            </button>
          </header>

          <main className="space-y-5">
            {tab === "home" ? (
              <DashboardHomeTab
                debtRemainingCents={debtRemainingCents}
                totalAccumulatedCents={finance.globalFinance.totalAccumulatedCents}
                totalRemainingToGoalCents={finance.globalFinance.totalRemainingToGoalCents}
                score={score}
                ringCaption={ringCaption}
                showAutopilotAction={activeDebts.length > 0 && psychology.autopilot.enabled}
                homeGoals={homeGoals}
                homeDebts={homeDebts}
                hideAmounts={hideAmounts}
                formatAmount={money}
                onApplyAutopilot={applyAutopilot}
                onOpenGoalsTab={() => setTab("goals")}
                onOpenDebtsTab={() => setTab("debts")}
                onOpenGoal={openGoalPage}
                onAddPayment={openPayment}
                onGoalTransfer={setTransferGoal}
                onGoalExpense={setExpenseGoal}
                onDelete={setPendingDelete}
              />
            ) : null}

            {tab === "goals" || tab === "debts" ? (
              <DashboardItemsTab
                tab={tab}
                listedItems={listedItems}
                selectedRecord={selectedRecord}
                recordQuery={recordQuery}
                recordQueryNormalized={recordQueryNormalized}
                statusFilter={finance.statusFilter}
                hideAmounts={hideAmounts}
                onRecordQueryChange={setRecordQuery}
                onStatusFilterChange={finance.setStatusFilter}
                onSelectRecord={setSelectedRecordId}
                onOpenAddGoal={() => setShowAddGoal(true)}
                onOpenAddDebt={() => setShowAddDebt(true)}
                onAddPayment={openPayment}
                onAddAdvance={(id, amountCents, givenAt, note) => {
                  finance.addDebtAdvance(id, amountCents, givenAt, note);
                  showToast("Добавлено");
                }}
                onRecordPayment={(id, amountCents, paidAt) => {
                  const result = finance.recordDebtPayment(id, amountCents, paidAt);
                  showToast(result.ok ? "Операция сохранена" : (result.error ?? "Не удалось применить платёж"));
                }}
                onOpenGoal={openGoalPage}
                onGoalTransfer={setTransferGoal}
                onGoalExpense={setExpenseGoal}
                onDelete={setPendingDelete}
              />
            ) : null}

            {tab === "notes" ? <NotesPanel hideAmounts={hideAmounts} /> : null}
          </main>
        </>
      )}

      <PaymentModal
        item={paymentItem}
        open={paymentItem !== null}
        initialAmountCents={paymentPrefillCents}
        onClose={() => {
          setPaymentItem(null);
          setPaymentPrefillCents(0);
        }}
        onSubmit={(id, amount) => {
          const result = finance.processPayment(id, amount);
          if (result.ok) {
            showToast("Операция сохранена");
          }
          return result;
        }}
      />

      <AmountModal
        open={transferGoal !== null}
        title={transferGoal ? `Перевод — ${transferGoal.name}` : "Перевод"}
        submitLabel="Перевести"
        onClose={() => setTransferGoal(null)}
        onSubmit={(amount) => {
          if (!transferGoal) return { ok: false, error: "Цель не выбрана" };
          const result = finance.addGoalTransfer(transferGoal.id, amount);
          if (result.ok) showToast("Перевод в цель выполнен");
          return result;
        }}
      />

      <AmountModal
        open={expenseGoal !== null}
        title={expenseGoal ? `Расход — ${expenseGoal.name}` : "Расход с цели"}
        submitLabel="Списать"
        onClose={() => setExpenseGoal(null)}
        onSubmit={(amount) => {
          if (!expenseGoal) return { ok: false, error: "Цель не выбрана" };
          const result = finance.addExpense(amount, "Общий", expenseGoal.id);
          if (result.ok) showToast("Расход с цели сохранён");
          return result;
        }}
      />

      <GoalFormModal
        open={showAddGoal}
        onClose={() => setShowAddGoal(false)}
        onSubmit={(input) => {
          finance.addGoal(input);
          showToast("Цель добавлена");
        }}
      />

      <DebtFormModal
        open={showAddDebt}
        onClose={() => setShowAddDebt(false)}
        onSubmit={(input) => {
          finance.addDebt(input);
          showToast("Долг добавлен");
        }}
      />

      <ConfirmDeleteModal
        open={pendingDelete !== null}
        title="Удалить запись?"
        message={
          pendingDelete
            ? `«${pendingDelete.name}» будет удалена без возможности восстановления.`
            : ""
        }
        onClose={() => setPendingDelete(null)}
        onConfirm={() => {
          if (pendingDelete) {
            finance.removeItem(pendingDelete.id);
            if (openGoalId === pendingDelete.id) setOpenGoalId(null);
            showToast("Запись удалена", "info");
          }
        }}
      />

    </div>
    </div>

    <AppTabBar
        tab={tab}
        onTabChange={changeTab}
        actions={[
          { label: "Новая цель", icon: Target, onClick: () => { changeTab("goals"); setShowAddGoal(true); } },
          { label: "Новый долг", icon: HandCoins, onClick: () => { changeTab("debts"); setShowAddDebt(true); } },
          { label: "Новая заметка", icon: Sparkles, onClick: () => changeTab("notes") },
        ]}
      />
    </>
  );
}
