package com.librarian.brokenapi.analyzer.result;

import com.librarian.brokenapi.analyzer.BrokenApiUsage;
import com.librarian.maven.dependency.module.MavenProjectModel;
import lombok.Getter;

import java.util.List;

@Getter
public class ExtractBrokenApiUsageResult {
    private final List<BrokenApiUsage> brokenApiUsageList;

    private final MavenProjectModel oldMavenProjectModel;

    private final MavenProjectModel newMavenProjectModel;

    public ExtractBrokenApiUsageResult(List<BrokenApiUsage> brokenApiUsageList, MavenProjectModel oldMavenProjectModel,
                                       MavenProjectModel newMavenProjectModel) {
        this.brokenApiUsageList = brokenApiUsageList;
        this.oldMavenProjectModel = oldMavenProjectModel;
        this.newMavenProjectModel = newMavenProjectModel;
    }
}
