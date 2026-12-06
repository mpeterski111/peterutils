package com.peter.peterutils;

import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.classfile.Annotation;
import java.lang.classfile.AnnotationValue;
import java.lang.classfile.AttributedElement;
import java.lang.classfile.Attributes;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.lang.classfile.MethodModel;
import java.lang.classfile.instruction.InvokeInstruction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Checks every registered mixin against the selected Minecraft JAR without starting the client. */
public final class MixinTargetChecks {
    private static final Map<String, ClassModel> CLASSES = new HashMap<>();
    private static final List<String> ERRORS = new ArrayList<>();
    private static final String MIXIN = "Lorg/spongepowered/asm/mixin/";

    public static void main(String[] args) throws IOException {
        int count = 0;
        try (var stream = MixinTargetChecks.class.getResourceAsStream("/peterutils.mixins.json")) {
            if (stream == null) throw new AssertionError("Missing mixin configuration");
            var config = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
            String prefix = config.get("package").getAsString().replace('.', '/') + "/";
            for (var entry : config.getAsJsonArray("client")) {
                String name = prefix + entry.getAsString().replace('.', '/');
                inspect(name);
                count++;
            }
        }
        if (!ERRORS.isEmpty()) throw new AssertionError(String.join("\n", ERRORS));
        System.out.println("All " + count + " registered mixin targets and invocation hooks match Minecraft.");
    }

    private static void inspect(String name) throws IOException {
        ClassModel mixin = read(name);
        Annotation annotation = annotations(mixin).stream()
            .filter(value -> value.className().equalsString(MIXIN + "Mixin;")).findFirst()
            .orElseThrow(() -> new AssertionError(name + " has no @Mixin annotation"));
        List<String> targets = new ArrayList<>();
        for (var value : array(value(annotation, "value"))) {
            String descriptor = ((AnnotationValue.OfClass) value).className().stringValue();
            targets.add(descriptor.substring(1, descriptor.length() - 1));
        }
        for (var value : array(value(annotation, "targets"))) {
            targets.add(((AnnotationValue.OfString) value).stringValue().replace('.', '/'));
        }
        if (targets.isEmpty()) ERRORS.add(name + " has no target classes");
        for (String targetName : targets) {
            ClassModel target = read(targetName);
            for (var field : mixin.fields()) {
                if (annotations(field).stream().anyMatch(value -> value.className().equalsString(MIXIN + "Shadow;"))
                    && !hasField(target, field.fieldName().stringValue(), field.fieldType().stringValue())) {
                    ERRORS.add(name + ": missing shadow field " + field.fieldName().stringValue());
                }
            }
            for (var method : mixin.methods()) {
                for (var hook : annotations(method)) {
                    String kind = hook.className().stringValue();
                    if (kind.equals(MIXIN + "gen/Accessor;")) {
                        String field = string(value(hook, "value"));
                        if (!hasField(target, field, null)) ERRORS.add(name + ": missing accessor field " + field);
                    } else if (kind.equals(MIXIN + "gen/Invoker;")) {
                        String selector = string(value(hook, "value")) + method.methodType().stringValue();
                        if (methods(target, selector).isEmpty()) ERRORS.add(name + ": missing invoker " + selector);
                    } else if (kind.startsWith(MIXIN + "injection/")) {
                        inspectInjection(name, target, hook);
                    }
                }
            }
        }
    }

    private static void inspectInjection(String name, ClassModel target, Annotation hook) {
        boolean optional = value(hook, "require") instanceof AnnotationValue.OfInt number && number.intValue() == 0;
        List<MethodModel> selected = new ArrayList<>();
        for (var selector : array(value(hook, "method"))) {
            String text = string(selector);
            var matches = methods(target, text);
            if (matches.isEmpty() && !optional) ERRORS.add(name + ": missing injection method " + text);
            selected.addAll(matches);
        }
        for (var atValue : array(value(hook, "at"))) {
            var at = ((AnnotationValue.OfAnnotation) atValue).annotation();
            String member = string(value(at, "target"));
            if (!string(value(at, "value")).equals("INVOKE") || member.isEmpty() || optional) continue;
            boolean found = selected.stream().flatMap(method -> method.code().stream())
                .flatMap(code -> code.elementStream())
                .anyMatch(element -> element instanceof InvokeInstruction invoke
                    && member.equals("L" + invoke.owner().asInternalName() + ";"
                        + invoke.name().stringValue() + invoke.type().stringValue()));
            if (!found) ERRORS.add(name + ": missing invocation " + member);
        }
    }

    private static List<MethodModel> methods(ClassModel target, String selector) {
        int descriptor = selector.indexOf('(');
        String name = descriptor < 0 ? selector : selector.substring(0, descriptor);
        String type = descriptor < 0 ? null : selector.substring(descriptor);
        return target.methods().stream().filter(method -> method.methodName().equalsString(name)
            && (type == null || method.methodType().equalsString(type))).toList();
    }

    private static boolean hasField(ClassModel target, String name, String type) throws IOException {
        if (target.fields().stream().anyMatch(field -> field.fieldName().equalsString(name)
            && (type == null || field.fieldType().equalsString(type)))) return true;
        return target.superclass().isPresent()
            && hasField(read(target.superclass().orElseThrow().asInternalName()), name, type);
    }

    private static List<Annotation> annotations(AttributedElement model) {
        List<Annotation> result = new ArrayList<>();
        model.findAttribute(Attributes.runtimeInvisibleAnnotations()).ifPresent(value -> result.addAll(value.annotations()));
        model.findAttribute(Attributes.runtimeVisibleAnnotations()).ifPresent(value -> result.addAll(value.annotations()));
        return result;
    }

    private static AnnotationValue value(Annotation annotation, String name) {
        return annotation.elements().stream().filter(element -> element.name().equalsString(name))
            .map(element -> element.value()).findFirst().orElse(null);
    }

    private static List<AnnotationValue> array(AnnotationValue value) {
        if (value == null) return List.of();
        return value instanceof AnnotationValue.OfArray array ? array.values() : List.of(value);
    }

    private static String string(AnnotationValue value) {
        return value instanceof AnnotationValue.OfString text ? text.stringValue() : "";
    }

    private static ClassModel read(String name) throws IOException {
        if (CLASSES.containsKey(name)) return CLASSES.get(name);
        try (var stream = MixinTargetChecks.class.getResourceAsStream("/" + name + ".class")) {
            if (stream == null) throw new AssertionError("Missing class " + name);
            ClassModel model = ClassFile.of().parse(stream.readAllBytes());
            CLASSES.put(name, model);
            return model;
        }
    }
}
