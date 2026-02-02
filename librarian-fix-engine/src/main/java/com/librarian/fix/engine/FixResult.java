package com.librarian.fix.engine;

import com.librarian.brokenapi.analyzer.BrokenApiUsage;
import com.librarian.fix.engine.enums.FixProcessEnum;
import lombok.Builder;
import lombok.Data;

import java.util.List;

@Builder
@Data
public class FixResult {
    private Boolean fixStatus;

    private FixProcessEnum fixType;

    private List<BrokenApiUsage> brokenApiUsageList;

    private List<BrokenApiUsage> addedBrokenApiUsageList;

    public boolean isFixed() {
        return fixType != FixProcessEnum.NOT_FIXED;
    }

    public boolean isNotFixed() {
        return fixType == FixProcessEnum.NOT_FIXED;
    }
}
