package com.hamdiwanis.d2.psi.impl;

import com.hamdiwanis.d2.psi.D2ElementFactory;
import com.intellij.lang.ASTNode;
import com.hamdiwanis.d2.psi.D2Property;
import com.hamdiwanis.d2.psi.D2Types;
import com.intellij.psi.PsiElement;

public class D2PsiImplUtil {

    public static String getKey(D2Property element) {
        ASTNode keyNode = element.getNode().findChildByType(D2Types.KEY);
        if (keyNode != null) {
            // IMPORTANT: Convert embedded escaped spaces to D2 spaces
            return keyNode.getText().replaceAll("\\\\ ", " ");
        } else {
            return null;
        }
    }

    public static String getValue(D2Property element) {
        ASTNode valueNode = element.getNode().findChildByType(D2Types.VALUE);
        if (valueNode != null) {
            return valueNode.getText();
        } else {
            return null;
        }
    }

    public static String getName(D2Property element) {
        return getKey(element);
    }

    public static PsiElement setName(D2Property element, String newName) {
        ASTNode keyNode = element.getNode().findChildByType(D2Types.KEY);
        if (keyNode != null) {
            D2Property property =
                    D2ElementFactory.createProperty(element.getProject(), newName);
            ASTNode newKeyNode = property.getFirstChild().getNode();
            element.getNode().replaceChild(keyNode, newKeyNode);
        }
        return element;
    }

    public static PsiElement getNameIdentifier(D2Property element) {
        ASTNode keyNode = element.getNode().findChildByType(D2Types.KEY);
        return keyNode != null ? keyNode.getPsi() : null;
    }

}
