package com.librarian.ast.analyzer.filter;

import org.eclipse.jdt.core.compiler.IProblem;

import java.io.File;
import java.util.Set;

public interface ProblemFilter {
    Integer CONSTRUCTOR_ERROR = 134217858;

    Integer ABSTRACTED_METHOD_NOT_IMPLEMENT_ERROR = 67109264;

    Integer PARAMETER_MISMATCH = 67108979;

    Set<String> IGNORED_FILE_NAMES = Set.of("module-info.java", "package-info.java");

    //the above is the ignored error type id
    Integer INFER_ELIDED_TYPES_ERROR = 16778094;

    Integer HIERARCHY_ERROR = 16777543;

    Integer UNINITIALIZED_FINAL_FIELD = 33554513;

    Integer INFER_INVOCATION_TYPE_ERROR = 16778275;

    Integer DANGLING_REFERENCE_ERROR = 603979903;

    Integer TARGET_NOT_FUNCTIONAL_INTERFACE = 553648781;

    Integer CLASSPATH_NOT_CORRECT_WITH_REFERENCING = 16777563;

    Integer INCORRECT_ARITY_PARAMETERIZED_TYPE = 16777741;

    Integer UNCLASSIFIED = 0;

    Set<String> BLACK_LIST = Set.of("com.google.common.truth.extensions.proto.ProtoSubjectTestBase.TestType", "com.google.common.truth.extensions.proto.ProtoSubjectTestBase", "com.google.common.collect.ImmutableMultimap<java.lang.Integer,com.google.protobuf.GeneratedMessageV3 & com.google.protobuf.MessageOrBuilder>",
            "com.google.common.collect.ImmutableMap<java.lang.Integer,com.google.protobuf.GeneratedMessageV3 & com.google.protobuf.MessageOrBuilder>", "com.google.common.truth.extensions.proto.TestMessage2", "com.google.common.truth.extensions.proto.TestMessage3", "com.google.common.truth.extensions.proto.ProtoSubjectTestBase.parse(String)",
            "com.google.protobuf.Message", "com.google.common.truth.Subject", "com.google.common.truth.extensions.proto.ProtoSubjectBuilder", "com.google.common.collect.ImmutableList<com.google.common.truth.extensions.proto.TestMessage2>", "com.google.common.truth.IterableSubject", "com.google.common.collect.ImmutableMap<java.lang.Integer,com.google.common.truth.extensions.proto.TestMessage2>",
            "com.google.common.truth.MapSubject", "com.google.common.collect.ImmutableMultimap<java.lang.Integer,com.google.common.truth.extensions.proto.TestMessage2>", "com.google.common.truth.MultimapSubject", "com.google.common.truth.extensions.proto.FieldScopes", "com.google.common.collect.ImmutableList<com.google.protobuf.GeneratedMessageV3 & com.google.protobuf.MessageOrBuilder>",
            "org.elasticsearch.common.settings.Setting<org.elasticsearch.common.unit.TimeValue>", "org.robotninjas.barge.rpc.ProtoRpcRaftClient", "org.sonar.plugins.stash.issue.collector.StashCollectorTest", "org.sonar.plugins.stash.issue.collector.StashCollector", "org.apache.maven.plugins.help.AbstractHelpMojo", "org.apache.maven.plugins.help.EvaluateMojo", "org.apache.maven.plugins.help.DescribeMojo");

    boolean filter(File sourceCodeFile, IProblem problem);
}
