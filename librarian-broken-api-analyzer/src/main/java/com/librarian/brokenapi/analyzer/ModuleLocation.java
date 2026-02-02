package com.librarian.brokenapi.analyzer;

import com.librarian.maven.dependency.module.MavenModule;
import lombok.Getter;
import lombok.Setter;

import java.io.File;

@Setter
@Getter
public class ModuleLocation {
    private MavenModule mavenModule;

    private File sourceDirectory;

    private File sourceOutputDirectory;

    private File testcaseDirectory;

    private File testcaseOutputDirectory;

    public static ModuleLocation fromMavenModule(MavenModule module) {
        ModuleLocation moduleLocation = new ModuleLocation();
        moduleLocation.setMavenModule(module);
        moduleLocation.setSourceDirectory(module.getSourceDirectory());
        moduleLocation.setTestcaseDirectory(module.getTestcaseDirectory());
        moduleLocation.setSourceOutputDirectory(module.getSourceOutputDirectory());
        moduleLocation.setTestcaseOutputDirectory(module.getTestcaseOutputDirectory());
        return moduleLocation;
    }
}
