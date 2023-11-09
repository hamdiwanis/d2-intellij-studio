package com.hamdiwanis.d2;

import com.intellij.codeInsight.daemon.RelatedItemLineMarkerInfo;
import com.intellij.codeInsight.daemon.RelatedItemLineMarkerProvider;
import com.intellij.codeInsight.navigation.NavigationGutterIconBuilder;
import com.intellij.openapi.project.Project;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiLiteralExpression;
import com.intellij.psi.impl.source.tree.java.PsiJavaTokenImpl;
import com.hamdiwanis.d2.psi.D2Property;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.List;

final class D2LineMarkerProvider extends RelatedItemLineMarkerProvider {

    @Override
    protected void collectNavigationMarkers(@NotNull PsiElement element,
                                            @NotNull Collection<? super RelatedItemLineMarkerInfo<?>> result) {
        // This must be an element with a literal expression as a parent
        if (!(element instanceof PsiJavaTokenImpl) || !(element.getParent() instanceof PsiLiteralExpression)) {
            return;
        }

        // The literal expression must start with the D2 language literal expression
        PsiLiteralExpression literalExpression = (PsiLiteralExpression) element.getParent();
        String value = literalExpression.getValue() instanceof String ? (String) literalExpression.getValue() : null;
        if ((value == null) ||
                !value.startsWith(D2Annotator.D2_PREFIX_STR + D2Annotator.D2_SEPARATOR_STR)) {
            return;
        }

        // Get the D2 language property usage
        Project project = element.getProject();
        String possibleProperties = value.substring(
                D2Annotator.D2_PREFIX_STR.length() + D2Annotator.D2_SEPARATOR_STR.length()
        );
        final List<D2Property> properties = D2Util.findProperties(project, possibleProperties);
        if (properties.size() > 0) {
            // Add the property to a collection of line marker info
            NavigationGutterIconBuilder<PsiElement> builder =
                    NavigationGutterIconBuilder.create(D2Icons.FILE)
                            .setTargets(properties)
                            .setTooltipText("Navigate to D2 language property");
            result.add(builder.createLineMarkerInfo(element));
        }
    }

}