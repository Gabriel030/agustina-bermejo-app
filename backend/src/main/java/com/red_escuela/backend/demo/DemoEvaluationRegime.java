package com.red_escuela.backend.demo;

import java.util.LinkedHashMap;
import java.util.Map;

public enum DemoEvaluationRegime {
    BIMONTHLY_TWO_EXAMS_TWO_COURSEWORK_PROMOTIONAL("Demo bimestral: 2 parciales y 2 TPs, promocional", "BIMONTHLY", 2, true, 4, 6, 7, 1, 2),
    QUARTERLY_TWO_EXAMS_PROMOTIONAL("Demo cuatrimestral: 2 parciales, promocional", "QUARTERLY", 2, true, 4, 6, 7, 1, 0),
    QUARTERLY_TWO_EXAMS_MANDATORY_FINAL("Demo cuatrimestral: 2 parciales, final obligatorio", "QUARTERLY", 2, true, 4, 6, null, 1, 0),
    QUARTERLY_TWO_EXAMS_NO_FINAL("Demo cuatrimestral: 2 parciales, sin final", "QUARTERLY", 2, false, 6, 6, null, 1, 0),
    BIMONTHLY_ONE_EXAM_NO_FINAL("Demo bimestral: 1 parcial, sin final", "BIMONTHLY", 1, false, 6, 6, null, 1, 0),
    ANNUAL_FOUR_EXAMS_PROMOTIONAL("Demo anual: 4 parciales, promocional", "ANNUAL", 4, true, 4, 6, 7, 2, 0),
    ANNUAL_FOUR_EXAMS_MANDATORY_FINAL("Demo anual: 4 parciales, final obligatorio", "ANNUAL", 4, true, 4, 6, null, 2, 0),
    ANNUAL_FOUR_EXAMS_NO_FINAL("Demo anual: 4 parciales, sin final", "ANNUAL", 4, false, 6, 6, null, 2, 0);

    private final String schemeName;
    private final String periodType;
    private final int examCount;
    private final boolean hasFinal;
    private final int minRegularGrade;
    private final int minApprovalGrade;
    private final Integer promotionMinGrade;
    private final int recoveryQuota;
    private final int courseworkCount;

    DemoEvaluationRegime(String schemeName, String periodType, int examCount, boolean hasFinal, int minRegularGrade,
                         int minApprovalGrade, Integer promotionMinGrade, int recoveryQuota, int courseworkCount) {
        this.schemeName = schemeName;
        this.periodType = periodType;
        this.examCount = examCount;
        this.hasFinal = hasFinal;
        this.minRegularGrade = minRegularGrade;
        this.minApprovalGrade = minApprovalGrade;
        this.promotionMinGrade = promotionMinGrade;
        this.recoveryQuota = recoveryQuota;
        this.courseworkCount = courseworkCount;
    }

    public static DemoEvaluationRegime at(int position) {
        return values()[Math.floorMod(position, values().length)];
    }

    public static DemoEvaluationRegime ofSchemeName(String schemeName) {
        for (DemoEvaluationRegime regime : values()) {
            if (regime.schemeName.equals(schemeName)) {
                return regime;
            }
        }
        return null;
    }

    public int courseworkCount() {
        return courseworkCount;
    }

    public String schemeName() {
        return schemeName;
    }

    public String periodType() {
        return periodType;
    }

    public Map<String, Object> schemeRequest() {
        Map<String, Object> scheme = new LinkedHashMap<>();
        scheme.put("name", schemeName);
        scheme.put("examCountExpected", examCount);
        scheme.put("hasFinal", hasFinal);
        if (hasFinal) {
            scheme.put("finalWeight", 0.5);
        }
        scheme.put("aggregationMethod", "SIMPLE_AVERAGE");
        scheme.put("minRegularGrade", minRegularGrade);
        scheme.put("minApprovalGrade", minApprovalGrade);
        if (promotionMinGrade != null) {
            scheme.put("promotionMinGrade", promotionMinGrade);
        }
        scheme.put("recoveryQuota", recoveryQuota);
        scheme.put("tpCountExpected", courseworkCount);
        return scheme;
    }
}
