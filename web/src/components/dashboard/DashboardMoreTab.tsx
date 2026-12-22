import { ArrowLeft, Sparkles } from "lucide-react";
import { AdvisorConversation } from "@/components/psychology/DebtAdvisorSheet";
import { PsychologySettingsPanel } from "@/components/psychology/PsychologySettingsPanel";
import { AppIcon } from "@/components/ui/SurfaceCard";
import type { useAppPsychology } from "@/hooks/useAppPsychology";
import type { FinancialItem } from "@/types/finance";

export interface DashboardMoreTabProps {
  showAdvisor: boolean;
  hideAmounts: boolean;
  psychology: ReturnType<typeof useAppPsychology>;
  items: FinancialItem[];
  onBack: () => void;
  onToggleAdvisor: () => void;
}

export function DashboardMoreTab({
  showAdvisor,
  hideAmounts,
  psychology,
  items,
  onBack,
  onToggleAdvisor,
}: DashboardMoreTabProps) {
  return (
    <section className="space-y-4">
      <button
        type="button"
        onClick={onBack}
        className="inline-flex items-center gap-2 text-sm font-semibold text-primary"
      >
        <AppIcon icon={ArrowLeft} size={16} className="text-primary" />
        Назад
      </button>
      <h1 className="text-2xl font-semibold tracking-tight">Настройки</h1>
      {showAdvisor ? (
        <AdvisorConversation
          messages={psychology.advisorHistory}
          onPrompt={(promptId) => psychology.askAdvisor(promptId, items)}
        />
      ) : (
        <PsychologySettingsPanel
          privacy={psychology.privacy}
          autopilot={psychology.autopilot}
          onPrivacyChange={psychology.updatePrivacy}
          onAutopilotChange={psychology.updateAutopilot}
          hideAmounts={hideAmounts}
        />
      )}
      <button
        type="button"
        onClick={onToggleAdvisor}
        className="pill-btn-secondary inline-flex items-center gap-1.5"
      >
        <AppIcon icon={Sparkles} size={14} />
        {showAdvisor ? "К настройкам" : "Советник"}
      </button>
    </section>
  );
}
