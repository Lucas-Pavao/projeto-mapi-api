package com.projeto.mapi.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Alerta de chuva por ponto (ADR 0026). Cada valor tem a origem anotada; nenhum foi escolhido olhando o teste.
 * Os de histerese, duração mínima e agrupamento vêm da validação da simulação do dado como chega (Etapa 3,
 * projeto-mapi-ai/reports/rain_v1b/), e até lá ficam neutros (desliga = liga, duração mínima 0).
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "mapi.alerta")
public class AlertaProperties {

    private boolean enabled = true;
    /** Modo sombra: grava e confere, não aparece como oficial. Só o Lucas desliga (ADR 0026). */
    private boolean shadow = true;
    /** Frescor do alerta (item 2.2): leitura mais nova do ponto com no máximo 15 min. Os 70 min servem à série. */
    private int freshnessMinutes = 15;
    /**
     * Onda 18 (ADR 0037, emenda 1): com os últimos 30 min secos, a leitura vale até 70 min (o Cemaden manda de hora em hora
     * sem chuva). 0 volta à regra só dos 15 min.
     */
    private int dryCadenceMinutes = 70;

    private Rain rain = new Rain();
    private Capacity capacity = new Capacity();
    private Flood flood = new Flood();
    private Refluxo refluxo = new Refluxo();
    /** Física da Fase 13 por ponto (docs/PRE-REGISTRO-FISICA-CANAIS.md): tudo desligado até o critério de adoção. */
    private Fisica fisica = new Fisica();
    /**
     * Lâmina do ADR 0026 ({@code POST /v1/bucket/point10}). Desligada pelo ADR 0030 (alerta único): o ciclo grava
     * {@code point_flood = DESLIGADO} e só mede latência. Ligar volta ao comportamento anterior (reversível).
     */
    private PontoBalde pontoBalde = new PontoBalde();

    @Data
    public static class PontoBalde {
        private boolean enabled = false;
    }
    private Latency latency = new Latency();

    @Data
    public static class Rain {
        /** L_liga. Nulo = o limiar de maior CSI que a IA devolve (models/v4/rain/metadata.json, 1 h: 0,1055). */
        private Double probOn;
        /** L_desliga. Nulo = igual a L_liga (sem histerese) até a Etapa 3 escolher. */
        private Double probOff;
        private int minDurationMinutes = 0;
        /** Sem renovação (p >= L_liga ou chuva acima da galeria) por 60 min, volta a NENHUM (prompt, item 3.1). */
        private int expiryMinutes = 60;
        /** Cancelamento: chuva abaixo de 0,2 mm nos últimos 30 min (prompt, item 3.1). */
        private int cancelDryMinutes = 30;
        private double dryMm = 0.2;
        /** Agrupamento: disparos separados por menos de 60 min de chuva abaixo de 0,2 mm são o mesmo evento. */
        private int eventGapMinutes = 60;
        /**
         * Chuva do ponto no passo de 10 min (Fase 15, ADR 0037): MAXIMO (ADR 0022, o de hoje), MAIS_PROXIMA ou IDW. Vale no
         * ciclo do alerta, na conferência diária e como padrão da exportação da série.
         */
        private com.projeto.mapi.service.alerta.PointRain10MinComposer.Metodo metodoChuvaPonto =
                com.projeto.mapi.service.alerta.PointRain10MinComposer.Metodo.MAXIMO;
    }

    @Data
    public static class Capacity {
        /** TR de projeto da microdrenagem (PARAMETROS-MODELO-FISICO.md, item 7: central 5 anos). */
        private double trYears = 5.0;
        /** Tempo de entrada Te (item 10: central 10 min). */
        private double teMinutes = 10.0;
    }

    @Data
    public static class Flood {
        /** h_crit (item 9: 15 cm). */
        private double hcritMm = 150.0;
        /** PROVAVEL se a projeção com o quantil de 50% chega a h_crit em até 60 min (fixado antes da reprise). */
        private int horizonMinutes = 60;
        private String projectionQuantile = "q50";
        /** O balde roda sobre as últimas 24 h da série de 10 min, a partir da lacuna mais recente. */
        private int seriesHours = 24;
        /** Precisa de pelo menos 6 h contínuas sem lacuna antes de agora; senão SEM_DADO (SERIE_INCOMPLETA). */
        private int minCompleteHours = 6;
        /**
         * Pontos com terreno em revisão: SEM_DADO, nunca NAO. Onda 16, Fase 3 (docs/ONDA16-FASE3-PONTOS.md): Ibura sai pela
         * regra da via citada (R2) e tem depressão no ponto (R3); Jaboatão sai com a posição nova (Av. Barão de Lucena na
         * margem do Duas Unas). Derby fica: o fundo da bacia está no canal da Agamenon, 2,51 m abaixo da rua, acima do topo
         * da curva cota-volume (R3b), e o balde não calcula lâmina ali. Antes: Derby, Ibura e Jaboatão.
         */
        private List<String> terrainReview = List.of("AGAMENON_DERBY");
        private double coefficientC = 0.86;
    }

    /**
     * Refluxo de maré na galeria (variante M1b; ADR 0009, emenda 3, 2026-11-21). A soleira de cada ponto é o menor fundo
     * de galeria do cadastro ESIG a até 150 m (referencial do MDT); vai ao NR somando Δ (emenda 1) e o viés do MDT.
     */
    @Data
    public static class Refluxo {
        private boolean enabled = true;
        /**
         * Modo do fator no alerta único (ADR 0030): OFF (não calcula), INFO (só a contribuição), NIVEL (muda o nível).
         */
        private String modo = "NIVEL";
        /** Desnível NR↔SGB pela RN 2603F (emenda 1): cota_NR = H + Δ. */
        private double deltaM = 0.821;
        /** Viés do MDT (MDT − RN), subtraído da soleira: soleira_NR = soleira_MDT − viés + Δ. 0 = cenário central. */
        private double viesMdtM = 0.0;
        /**
         * Cenário de viés (só sensibilidade, ADR 0030): MDT − RN = −0,369 m, mediana em 17 RRNN em terra
         * (docs/extratos/referencia-vertical.md:101). A soleira no NR sobe 0,369 m.
         */
        private Double viesMdtCenarioM = -0.369;
        private java.util.Map<String, Saida> pontos = defaults();

        @Data
        public static class Saida {
            /** Soleira (fundo do tubo de saída) no referencial do MDT, m. */
            private double soleiraMdtM;
            private double diametroM;
            /** Modo do refluxo neste ponto (OFF, INFO, NIVEL); nulo = o modo geral. */
            private String modo;

            static Saida of(double s, double d) {
                Saida x = new Saida(); x.soleiraMdtM = s; x.diametroM = d; return x;
            }

            static Saida of(double s, double d, String modo) {
                Saida x = of(s, d); x.modo = modo; return x;
            }
        }

        private static java.util.Map<String, Saida> defaults() {
            java.util.Map<String, Saida> m = new java.util.LinkedHashMap<>();
            // PV 31398 (Z − VLHFUNDO). INFO (onda 16, Fase 3): soleira 0,10 m NR, abaixo do nível médio do mar; a saída fica
            // fechada 81% do tempo em 5 anos de tábua. Sem comporta e bomba (não modeladas) a galeria viveria cheia de água do
            // mar: o fator mostra a contribuição, mas não muda o nível (projeto-mapi-ai/reports/fatores/RELATORIO.md).
            m.put("AV_RECIFE_IBURA", Saida.of(-0.72, 0.6, "INFO"));
            m.put("AGAMENON_DERBY", Saida.of(-1.03, 0.4));           // CG 9878
            m.put("MASCARENHAS_IMBIRIBEIRA", Saida.of(0.638, 0.6));  // CG 88084
            return m;
        }
    }

    @Data
    public static class Fisica {
        private java.util.Map<String, Ponto> pontos = new java.util.LinkedHashMap<>();

        @Data
        public static class Ponto {
            /** VIA_CITADA (Fase 3) ou QUALQUER_VIA_CAPTACAO (regra A). */
            private String areaRegra = "VIA_CITADA";
            /** LINEAR (ADR 0009 emenda 3) ou CARGA (regra B). */
            private String refluxoRegra = "LINEAR";
            /** Canal ao lado do ponto (regra D): OFF, INFO ou NIVEL. */
            private String canalModo = "OFF";
            /** Modo da limpeza (regra C) no ponto; nulo = o geral (mapi.limpeza.modo-no-alerta). */
            private String limpezaModo;
        }
    }

    @Data
    public static class Latency {
        /** Orçamento (item 2.1): da estação ao envio pelo SSE, p90 abaixo de 5 min em hora com chuva. */
        private int budgetP90Minutes = 5;
        /** Hora com chuva: 0,2 mm ou mais. */
        private double wetHourMm = 0.2;
    }
}
