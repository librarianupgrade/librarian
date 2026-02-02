package com.librarian.brokenapi.analyzer.result;

import com.librarian.brokenapi.analyzer.BrokenApi;
import com.librarian.maven.dependency.module.MavenProjectModel;
import lombok.Getter;

import java.util.List;

@Getter
public class ExtractBrokenApiResult {
    private final List<BrokenApi> brokenApiList;

    private final MavenProjectModel oldMavenProjectModel;

    private final MavenProjectModel newMavenProjectModel;

    public ExtractBrokenApiResult(List<BrokenApi> brokenApiList, MavenProjectModel oldMavenProjectModel,
                                  MavenProjectModel newMavenProjectModel) {
        this.brokenApiList = brokenApiList;
        this.oldMavenProjectModel = oldMavenProjectModel;
        this.newMavenProjectModel = newMavenProjectModel;
    }
}
