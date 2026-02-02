package com.librarian.fix.engine.llm.entity;

import com.librarian.hint.extraction.property.MethodProperty;
import lombok.Data;

@Data
public class MethodModificationMapping {
    private MethodProperty oldMethodProperty;

    private MethodProperty newMethodProperty;

    public MethodModificationMapping(MethodProperty oldMethodProperty, MethodProperty newMethodProperty) {
        this.oldMethodProperty = oldMethodProperty;
        this.newMethodProperty = newMethodProperty;
    }
}
