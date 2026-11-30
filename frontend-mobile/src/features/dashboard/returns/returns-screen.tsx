import { Theme } from "@/constants/theme";

import { AlertListScreen } from "../components/alert-list-screen";
import { LateExamCard } from "../home/late-exam-card";
import { useRequest } from "../home/use-request";
import { fetchTotalPatients } from "../services/indicators-api";
import { useReturns } from "./use-returns";

export function ReturnsScreen() {
  const { alerts, error, isLoading } = useReturns();
  const total = useRequest(fetchTotalPatients);
  return (
    <AlertListScreen
      alerts={alerts}
      error={error}
      isLoading={isLoading}
      eyebrow="Sem retorno"
      accent={Theme.error}
      title="Precisam de retorno"
      totalPatients={total.data}
      description="Ver e tratar há mais de 2 meses ou EZT/biópsia há mais de 3 meses sem nova consulta."
      footer={<LateExamCard />}
    />
  );
}
