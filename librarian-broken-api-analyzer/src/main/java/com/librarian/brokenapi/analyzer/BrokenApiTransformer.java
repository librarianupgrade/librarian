package com.librarian.brokenapi.analyzer;

import cn.hutool.core.io.FileUtil;
import com.librarian.ast.analyzer.EnhancedMavenProjectCompilationAnalyzer;
import com.librarian.ast.analyzer.domain.DeprecationResult;
import com.librarian.ast.analyzer.domain.ErrorResult;
import com.librarian.brokenapi.analyzer.locator.DeprecationProblemLocation;
import com.librarian.brokenapi.analyzer.locator.ErrorProblemLocation;
import com.librarian.brokenapi.analyzer.locator.deprecation.DeprecationHandler;
import com.librarian.brokenapi.analyzer.locator.deprecation.DeprecationProblemHandlerFactory;
import com.librarian.brokenapi.analyzer.locator.error.ErrorHandler;
import com.librarian.brokenapi.analyzer.locator.error.ErrorProblemHandlerFactory;
import com.librarian.common.enums.FixTypeEnum;
import com.librarian.maven.dependency.DependencyNode;
import com.librarian.maven.dependency.DependencyReLocator;
import com.librarian.maven.dependency.DependencyTreeResolver;
import com.librarian.maven.dependency.module.MavenModule;
import com.librarian.maven.dependency.module.MavenProjectModel;
import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

@Slf4j
public class BrokenApiTransformer {

    private final EnhancedMavenProjectCompilationAnalyzer compilationAnalyzer;

    private final FixTypeEnum fixTypeEnum;

    private final List<ErrorProblemLocation> errorProblemList;

    private final List<DeprecationProblemLocation> deprecationProblemList;

    private final MavenProjectModel oldMavenProjectModel;

    private final MavenProjectModel newMavenProjectModel;

    private final List<BrokenApi> brokenApiList;

    public BrokenApiTransformer(EnhancedMavenProjectCompilationAnalyzer compilationAnalyzer,
                                FixTypeEnum fixTypeEnum) {
        this.compilationAnalyzer = compilationAnalyzer;
        this.fixTypeEnum = fixTypeEnum;
        this.errorProblemList = new ArrayList<>();
        this.deprecationProblemList = new ArrayList<>();
        this.oldMavenProjectModel = compilationAnalyzer.getOldProjectModel();
        this.newMavenProjectModel = compilationAnalyzer.getNewProjectModel();
        this.brokenApiList = new ArrayList<>();
        startTransform();
    }

    private void startTransform() {
        switch (fixTypeEnum) {
            case FixCompilationError:
                locateErrorDependencies(compilationAnalyzer.getErrorResults());
                break;
            case FixDeprecation:
                locateDeprecationDependencies(compilationAnalyzer.getDeprecationResults());
                break;
            case Both:
                locateErrorDependencies(compilationAnalyzer.getErrorResults());
                locateDeprecationDependencies(compilationAnalyzer.getDeprecationResults());
                break;
        }
    }

    private boolean isSNAPSHOTVersion(DependencyNode node) {
        if (node.getVersion() == null) return true;
        return node.getVersion().contains("SNAPSHOT");
    }

    private ModuleLocation locateBrokenModule(BrokenApi brokenApi, MavenModule rootModule) {
        File brokenFile = brokenApi.getCodeFile();
        ModuleLocation moduleLocation = depthFirstSearchBrokenModule(brokenFile, rootModule);

        if (moduleLocation == null) {
            throw new RuntimeException("Located Maven Module is null, but it is impossible");
        }
        return moduleLocation;
    }

    private ModuleLocation depthFirstSearchBrokenModule(File brokenFile, MavenModule currentModule) {
        if (currentModule.getModulePom()) {
            for (MavenModule subModule : currentModule.getSubModules()) {
                ModuleLocation locatedLocation = depthFirstSearchBrokenModule(brokenFile, subModule);
                if (locatedLocation != null) {
                    return locatedLocation;
                }
            }
        } else {
            File moduleDir = currentModule.getModuleDir();
            if (FileUtil.isSub(moduleDir, brokenFile)) {
                return ModuleLocation.fromMavenModule(currentModule);
            } else {
                return null;
            }
        }
        return null;
    }

    private void locateErrorDependencies(List<ErrorResult> results) {
        for (ErrorResult result : results) {
            BrokenApi brokenApi = BrokenApi.fromErrorResult(result);

            // process the module contains the error
            ModuleLocation locatedModuleLocation = locateBrokenModule(brokenApi, oldMavenProjectModel.getRootModule());
            brokenApi.setModuleLocation(locatedModuleLocation);

            // process the dependency lead to error
            DependencyNode dependencyNode = processError(brokenApi);
            if (dependencyNode != null && !isSNAPSHOTVersion(dependencyNode) && dependencyNode != DependencyNode.SELF) {
                ErrorProblemLocation errorProblemLocation = new ErrorProblemLocation();
                errorProblemLocation.setModuleName(dependencyNode.getModuleName());
                errorProblemLocation.setErrorResult(result);
                errorProblemLocation.setGroupId(dependencyNode.getGroupId());
                errorProblemLocation.setArtifactId(dependencyNode.getArtifactId());

                DependencyTreeResolver oldDependencyTreeResolver = oldMavenProjectModel.getModuleDependencyMap().get(dependencyNode.getModuleName());
                DependencyTreeResolver newDependencyTreeResolver = newMavenProjectModel.getModuleDependencyMap().get(dependencyNode.getModuleName());
                String oldVersion = oldDependencyTreeResolver.getDependencyVersionMap().get(dependencyNode.getShortSignature());
                if (oldVersion == null) {
                    // maybe relocate the dependency position
                    String relocateDependencyShortSignature = DependencyReLocator.relocate(dependencyNode);
                    oldVersion = oldDependencyTreeResolver.getDependencyVersionMap().get(relocateDependencyShortSignature);
                    if (oldVersion != null) {
                        DependencyNode.ShortSignaturePair shortSignaturePair = DependencyNode.toShortSignaturePair(relocateDependencyShortSignature);
                        if (shortSignaturePair != null) {
                            errorProblemLocation.setGroupId(shortSignaturePair.getGroupId());
                            errorProblemLocation.setArtifactId(shortSignaturePair.getArtifactId());
                        }
                    }
                }

                String newVersion = newDependencyTreeResolver.getDependencyVersionMap().get(dependencyNode.getShortSignature());
                if (newVersion == null) {
                    // maybe relocate the dependency position
                    String relocateDependencyShortSignature = DependencyReLocator.relocate(dependencyNode);
                    newVersion = newDependencyTreeResolver.getDependencyVersionMap().get(relocateDependencyShortSignature);
                }

                errorProblemLocation.setOldVersion(oldVersion);
                errorProblemLocation.setNewVersion(newVersion);

                if (oldVersion != null && newVersion == null) {
                    // indicates that the transitive dependency has been removed in the new version.
                    errorProblemLocation.setTransitiveDependencyRemoved(true);
                    errorProblemLocation.setTransitiveDependency(dependencyNode);
                    dependencyNode = oldDependencyTreeResolver.getParentDependency(dependencyNode);

                    errorProblemLocation.setGroupId(dependencyNode.getGroupId());
                    errorProblemLocation.setArtifactId(dependencyNode.getArtifactId());
                    oldVersion = oldDependencyTreeResolver.getDependencyVersionMap().get(dependencyNode.getShortSignature());
                    if (oldVersion == null) {
                        // maybe relocate the dependency position
                        String relocateDependencyShortSignature = DependencyReLocator.relocate(dependencyNode);
                        oldVersion = oldDependencyTreeResolver.getDependencyVersionMap().get(relocateDependencyShortSignature);
                    }

                    newVersion = newDependencyTreeResolver.getDependencyVersionMap().get(dependencyNode.getShortSignature());
                    if (newVersion == null) {
                        // maybe relocate the dependency position
                        String relocateDependencyShortSignature = DependencyReLocator.relocate(dependencyNode);
                        newVersion = newDependencyTreeResolver.getDependencyVersionMap().get(relocateDependencyShortSignature);
                    }
                    errorProblemLocation.setOldVersion(oldVersion);
                    errorProblemLocation.setNewVersion(newVersion);
                }
                brokenApi.setErrorProblemLocation(errorProblemLocation);
                this.errorProblemList.add(errorProblemLocation);
            }
            brokenApiList.add(brokenApi);
        }
    }

    private DependencyNode processError(BrokenApi brokenApi) {
        ErrorHandler handler = ErrorProblemHandlerFactory.getHandler(brokenApi.getErrorType());
        if (handler == null) {
            log.warn("No handler found for error problem: {}", brokenApi);
            return null;
        }

        return handler.handle(brokenApi);
    }

    private void locateDeprecationDependencies(List<DeprecationResult> results) {
        for (DeprecationResult result : results) {
            BrokenApi brokenApi = BrokenApi.fromDeprecationResult(result);

            // process the module contains the deprecation
            ModuleLocation locatedModuleLocation = locateBrokenModule(brokenApi, oldMavenProjectModel.getRootModule());
            brokenApi.setModuleLocation(locatedModuleLocation);

            // process the dependency lead to deprecation
            DependencyNode dependencyNode = processDeprecation(brokenApi);
            if (dependencyNode != null && dependencyNode != DependencyNode.SELF) {
                DeprecationProblemLocation deprecationProblemLocation = new DeprecationProblemLocation();
                deprecationProblemLocation.setGroupId(dependencyNode.getGroupId());
                deprecationProblemLocation.setArtifactId(dependencyNode.getArtifactId());
                deprecationProblemLocation.setModuleName(dependencyNode.getModuleName());
                deprecationProblemLocation.setDeprecationResult(result);
                DependencyTreeResolver oldDependencyTreeResolver = oldMavenProjectModel.getModuleDependencyMap().get(dependencyNode.getModuleName());
                DependencyTreeResolver newDependencyTreeResolver = newMavenProjectModel.getModuleDependencyMap().get(dependencyNode.getModuleName());
                deprecationProblemLocation.setOldVersion(oldDependencyTreeResolver.getDependencyVersionMap().get(dependencyNode.getShortSignature()));
                deprecationProblemLocation.setNewVersion(newDependencyTreeResolver.getDependencyVersionMap().get(dependencyNode.getShortSignature()));
                brokenApi.setDeprecationProblemLocation(deprecationProblemLocation);
                this.deprecationProblemList.add(deprecationProblemLocation);
            }
            brokenApiList.add(brokenApi);
        }
    }

    private DependencyNode processDeprecation(BrokenApi brokenApi) {
        DeprecationHandler handler = DeprecationProblemHandlerFactory.getHandler(brokenApi.getErrorType());
        if (handler == null) {
            log.warn("No handler found for deprecation problem: {}", brokenApi);
            return null;
        }
        return handler.handle(brokenApi);
    }

    public List<ErrorProblemLocation> getErrorProblemList() {
        return errorProblemList;
    }

    public List<DeprecationProblemLocation> getDeprecationProblemList() {
        return deprecationProblemList;
    }

    public List<BrokenApi> getBrokenApiList() {
        return brokenApiList;
    }
}
