package com.librarian.mapping;

import com.github.gumtreediff.client.Run;
import com.github.gumtreediff.gen.TreeGenerators;
import com.github.gumtreediff.matchers.MappingStore;
import com.github.gumtreediff.matchers.Matchers;
import com.github.gumtreediff.tree.Tree;
import com.github.gumtreediff.tree.TreeContext;

import java.io.File;
import java.io.IOException;

/**
 * Adapt to GumTree: build the JDT AST, run the matching, and return the node mappings
 */
public class GumTreeAdapter {
    static MappingStore computeMappings(File src, File dst) throws IOException {
        // Ensure generators are registered (Run.initGenerators is provided in client.diff).
        Run.initGenerators();

        TreeContext sCtx = TreeGenerators.getInstance().getTree(src.getAbsolutePath());
        TreeContext dCtx = TreeGenerators.getInstance().getTree(dst.getAbsolutePath());

        Tree s = sCtx.getRoot();
        Tree d = dCtx.getRoot();

        var matcher = Matchers.getInstance().getMatcher();
        return matcher.match(s, d);
    }
}