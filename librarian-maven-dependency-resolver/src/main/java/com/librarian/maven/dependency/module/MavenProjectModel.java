package com.librarian.maven.dependency.module;

import cn.hutool.core.io.FileUtil;
import com.librarian.common.util.CopyUtil;
import com.librarian.maven.dependency.DependencyNode;
import com.librarian.maven.dependency.DependencyTreeResolver;
import com.librarian.maven.dependency.POMFileHelper;
import com.librarian.maven.dependency.SingleMavenProjectTreeResolver;
import com.librarian.maven.dependency.action.MavenDependencyAction;
import org.apache.maven.model.Model;
import org.apache.maven.model.io.xpp3.MavenXpp3Reader;

import java.io.File;
import java.io.FileReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MavenProjectModel {

    private static final String POM_FILE_NAME = "pom.xml";
    private static final String DELIMITER = File.separator;
    private final File rootProjectDir;
    private final File rootPomFile;
    private final List<String> moduleNameList;
    private final Map<String, File> moduleMap; // Module Name ---> module File
    private final Map<String, DependencyTreeResolver> moduleDependencyMap; // Module Name ---> Dependency Tree Resolver
    private final MavenModule rootModule; // Module Tree Structure
    private final List<String> parsePath; // parse path
    private String classpathFileName;
    private String dependencyTreeFileName;

    public MavenProjectModel(String mavenProjectPath, String classpathFileName, String dependencyTreeFileName) throws Exception {
        this(FileUtil.file(mavenProjectPath), classpathFileName, dependencyTreeFileName);
    }

    public MavenProjectModel(File mavenProjectDir, String classpathFileName, String dependencyTreeFileName) throws Exception {
        this.rootProjectDir = mavenProjectDir;
        if (rootProjectDir == null || !rootProjectDir.isDirectory()) {
            throw new IllegalArgumentException("Invalid argument: 'projectDir' should be a non-null directory.");
        }

        this.rootPomFile = FileUtil.file(rootProjectDir, POM_FILE_NAME);
        if (!rootPomFile.exists() || !rootPomFile.exists()) {
            throw new IllegalArgumentException("POM file does not exist: " + rootPomFile.getAbsolutePath());
        }
        this.classpathFileName = classpathFileName;
        this.dependencyTreeFileName = dependencyTreeFileName;

        // generate the classpath file and dependency tree file for each module in the maven project
        initMavenProjectEnv();

        this.moduleNameList = new ArrayList<>();
        this.moduleMap = new HashMap<>();
        this.moduleDependencyMap = new HashMap<>();
        this.parsePath = new ArrayList<>();
        this.rootModule = parseProject(rootPomFile, POMFileHelper.getProperty(rootPomFile));
    }

    private void initMavenProjectEnv() {
        MavenDependencyAction rootDependencyAction = new MavenDependencyAction(rootPomFile, classpathFileName, dependencyTreeFileName);
        rootDependencyAction.buildClassPath();
        rootDependencyAction.generateDependencyTree();
    }

    private MavenModule parseProject(File pomFile, Map<String, String> parentProperties) throws Exception {
        MavenXpp3Reader reader = new MavenXpp3Reader();
        Model model = reader.read(new FileReader(pomFile));
        String groupId = model.getGroupId();
        String artifactId = model.getArtifactId();
        String version = model.getVersion();
        File moduleDir = pomFile.getParentFile();

        String currentModuleName = String.join(DELIMITER, parsePath);
        SingleMavenProjectTreeResolver singleModuleTreeResolver = new SingleMavenProjectTreeResolver(moduleDir, currentModuleName, classpathFileName, dependencyTreeFileName);
        moduleDependencyMap.put(currentModuleName, singleModuleTreeResolver);
        moduleMap.put(currentModuleName, moduleDir);

        MavenModule rootNode = new MavenModule(groupId, artifactId, version, moduleDir, model, singleModuleTreeResolver);

        if (model.getModules() != null && !model.getModules().isEmpty()) {
            // it is a pom module
            for (String moduleName : model.getModules()) {
                moduleNameList.add(moduleName);
                File moduleFile = FileUtil.file(moduleDir, moduleName);
                File modulePomFile = FileUtil.file(moduleFile, POM_FILE_NAME);
                parsePath.add(moduleName);
                Map<String, String> moduleProperties = POMFileHelper.getProperty(modulePomFile);
                rootNode.addSubModule(parseProject(modulePomFile, POMFileHelper.mergeProperty(parentProperties, moduleProperties)));
                parsePath.remove(parsePath.size() - 1);
            }
        } else {
            // it is a jar module
            rootNode.setModulePom(false);
            rootNode.setSourceDirectory(POMFileHelper.getSourceDirectory(pomFile, parentProperties));
            rootNode.setTestcaseDirectory(POMFileHelper.getTestcaseDirectory(pomFile, parentProperties));
            rootNode.setSourceOutputDirectory(POMFileHelper.getSourceOutputDirectory(pomFile, parentProperties));
            rootNode.setTestcaseOutputDirectory(POMFileHelper.getTestcaseOutputDirectory(pomFile, parentProperties));
        }
        return rootNode;
    }

    public List<DependencyNode> getAllDependencyNodes() {
        return getDependencyNodesFromModule(rootModule);
    }

    private List<DependencyNode> getDependencyNodesFromModule(MavenModule module) {
        List<DependencyNode> dependencyNodeList = new ArrayList<>();
        if (module.getModulePom()) {
            for (MavenModule subModule : module.getSubModules()) {
                List<DependencyNode> subDependencyNodeList = getDependencyNodesFromModule(subModule);
                dependencyNodeList.addAll(subDependencyNodeList);
            }
        } else {
            SingleMavenProjectTreeResolver treeResolver = module.getTreeResolver();
            DependencyNode rootNode = treeResolver.getTreeRootNode();
            return rootNode.getDependencyNodeWithTransitiveNode();
        }
        return dependencyNodeList;
    }

    public List<String> getClasspathList() {
        return getClasspathList(rootModule);
    }

    private List<String> getClasspathList(MavenModule module) {
        List<String> classpathList = new ArrayList<>();
        if (module.getModulePom()) {
            for (MavenModule subModule : module.getSubModules()) {
                List<String> subClasspathList = getClasspathList(subModule);
                classpathList.addAll(subClasspathList);
            }
        } else {
            if (FileUtil.exist(module.getSourceOutputDirectory())) {
                classpathList.add(module.getSourceOutputDirectory().getAbsolutePath());
            }
            if (FileUtil.exist(module.getTestcaseOutputDirectory())) {
                classpathList.add(module.getTestcaseOutputDirectory().getAbsolutePath());
            }
        }
        return classpathList;
    }

    public Map<String, File> getModuleMap() {
        return moduleMap;
    }

    public Map<String, DependencyTreeResolver> getModuleDependencyMap() {
        return moduleDependencyMap;
    }

    public File getRootPomFile() {
        return rootPomFile;
    }

    public File getRootProjectDir() {
        return rootProjectDir;
    }

    public MavenModule getRootModule() {
        return rootModule;
    }

    public List<String> getModuleNameList() {
        return moduleNameList;
    }

    public void printModuleTree(MavenModule node, String prefix) {
        System.out.println(prefix + "- " + node.getModuleName() + " " + node.getModulePom());
        for (MavenModule subModule : node.getSubModules()) {
            printModuleTree(subModule, prefix + "  ");
        }
    }

    public void copyProjectDependencyJars(String targetCopyJarDirName) {
        SingleMavenProjectTreeResolver treeResolver = rootModule.getTreeResolver();
        List<File> dependencyJars = treeResolver.getDependencyJars();
        File targetCopyDir = FileUtil.file(rootModule.getModuleDir(), targetCopyJarDirName);
        CopyUtil.batchCopy(dependencyJars, targetCopyDir);

        for (MavenModule subModule : rootModule.getSubModules()) {
            recursiveCopyDependencyJars(subModule, targetCopyJarDirName);
        }
    }

    public List<File> getAllSourceDirectory() {
        List<File> sourceDirectoryList = new ArrayList<>();
        depthFirstSearchSourceDirectory(this.rootModule, sourceDirectoryList);
        return sourceDirectoryList;
    }

    private void depthFirstSearchSourceDirectory(MavenModule module, List<File> sourceDirectoryList) {
        if (module.getModulePom()) {
            for (MavenModule subModule : module.getSubModules()) {
                depthFirstSearchSourceDirectory(subModule, sourceDirectoryList);
            }
        } else {
            File sourceDirectory = module.getSourceDirectory();
            if (FileUtil.exist(sourceDirectory)) {
                sourceDirectoryList.add(sourceDirectory);
            }

            File testcaseDirectory = module.getTestcaseDirectory();
            if (FileUtil.exist(testcaseDirectory)) {
                sourceDirectoryList.add(testcaseDirectory);
            }
        }
    }


    private void recursiveCopyDependencyJars(MavenModule module, String targetCopyJarDirName) {
        SingleMavenProjectTreeResolver treeResolver = module.getTreeResolver();
        List<File> dependencyJars = treeResolver.getDependencyJars();
        File targetCopyDir = FileUtil.file(module.getModuleDir(), targetCopyJarDirName);
        CopyUtil.batchCopy(dependencyJars, targetCopyDir);
        for (MavenModule subModule : module.getSubModules()) {
            recursiveCopyDependencyJars(subModule, targetCopyJarDirName);
        }
    }
}
