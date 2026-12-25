package com.red_escuela.backend.shared.export;

import java.util.List;

public interface ExportFrameProvider {

    ExportFrame frameWith(String filtersDescription, List<ExportSigner> signers);
}
