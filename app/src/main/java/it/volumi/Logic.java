package it.volumi;

/** Calcoli puri, senza dipendenze da Android. */
final class Logic {
    /** Quanto il telefono si avvicina a un profilo: entro il 10%, entro il 25%, oltre. */
    enum Match { GREEN, YELLOW, RED }

    private Logic() {}

    /** Distanza dal valore previsto, in centesimi della scala del canale. */
    static float distance(int now, int target, int max) {
        return Math.abs(now - target) * 100f / max;
    }

    static Match match(float worstDistance) {
        return worstDistance <= 10 ? Match.GREEN : worstDistance <= 25 ? Match.YELLOW : Match.RED;
    }

    /** Converte una percentuale nel livello piu' vicino che il telefono puo' davvero impostare. */
    static int targetIndex(int percent, int min, int max) {
        return Math.max(min, Math.min(max, Math.round(percent * max / 100f)));
    }
}
