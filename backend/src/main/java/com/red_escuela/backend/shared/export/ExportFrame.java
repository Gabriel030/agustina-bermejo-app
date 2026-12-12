package com.red_escuela.backend.shared.export;

import java.util.List;

public record ExportFrame(String institutionName, byte[] logoPng, String filtersDescription, String issuedAt,
                          List<ExportSigner> signers) {

    public ExportFrame {
        signers = signers == null ? List.of() : List.copyOf(signers);
    }
}
