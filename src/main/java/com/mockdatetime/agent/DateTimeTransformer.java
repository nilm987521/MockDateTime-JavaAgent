package com.mockdatetime.agent;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.lang.instrument.ClassFileTransformer;
import java.lang.instrument.IllegalClassFormatException;
import java.security.ProtectionDomain;

/**
 * Bytecode transformer that intercepts Date and LocalDateTime instantiation
 * and replaces them with mocked values.
 */
public class DateTimeTransformer implements ClassFileTransformer {

    @Override
    public byte[] transform(ClassLoader loader, String className, Class<?> classBeingRedefined,
                            ProtectionDomain protectionDomain, byte[] classfileBuffer)
            throws IllegalClassFormatException {

        // Skip our own classes to avoid recursion (except Example for testing)
        if (className != null && className.startsWith("com/mockdatetime/agent") &&
            !className.contains("Example") && !className.contains("TestApp")) {
            return null;
        }

        // Skip JDK internal classes to avoid classloader issues
        if (className != null) {
            // Skip sun.*, jdk.*, java/lang/invoke/*
            if (className.startsWith("sun/") ||
                className.startsWith("jdk/") ||
                className.startsWith("java/lang/invoke/")) {
                return null;
            }

            // Allow java/util/* (including Date class) to be transformed
            // This allows new Date() to be mocked indirectly through System.currentTimeMillis()
            // Allow java/time/* classes (Clock, Instant, etc.) - needed for LocalDateTime.now()
        }

        try {
            ClassReader cr = new ClassReader(classfileBuffer);
            ClassWriter cw = new ClassWriter(cr, ClassWriter.COMPUTE_MAXS);
            DateTimeClassVisitor cv = new DateTimeClassVisitor(Opcodes.ASM9, cw);
            cr.accept(cv, ClassReader.EXPAND_FRAMES);
            return cw.toByteArray();
        } catch (Exception e) {
            // If transformation fails, return original bytecode
            return null;
        }
    }

    private static class DateTimeClassVisitor extends ClassVisitor {
        private String currentClassName;
        private boolean transformed = false;

        public DateTimeClassVisitor(int api, ClassVisitor cv) {
            super(api, cv);
        }

        @Override
        public void visit(int version, int access, String name, String signature,
                         String superName, String[] interfaces) {
            this.currentClassName = name;
            super.visit(version, access, name, signature, superName, interfaces);
        }

        @Override
        public MethodVisitor visitMethod(int access, String name, String descriptor,
                                         String signature, String[] exceptions) {
            MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
            DateTimeMethodVisitor dmv = new DateTimeMethodVisitor(api, mv, access, name, descriptor);
            dmv.setClassVisitor(this);
            return dmv;
        }

        public void markTransformed() {
            this.transformed = true;
        }

        public boolean wasTransformed() {
            return transformed;
        }
    }

    private static class DateTimeMethodVisitor extends MethodVisitor implements Opcodes {
        private DateTimeClassVisitor classVisitor;

        protected DateTimeMethodVisitor(int api, MethodVisitor mv, int access,
                                       String name, String descriptor) {
            super(api, mv);
        }

        public void setClassVisitor(DateTimeClassVisitor cv) {
            this.classVisitor = cv;
        }

        @Override
        public void visitMethodInsn(int opcode, String owner, String name,
                                   String descriptor, boolean isInterface) {
            // NOTE: We do NOT intercept new Date() constructor as it causes JVM crashes
            // Instead, we intercept Date methods like getTime() if needed

            // Intercept: LocalDateTime.now()
            if (opcode == INVOKESTATIC && "java/time/LocalDateTime".equals(owner) &&
                "now".equals(name) && "()Ljava/time/LocalDateTime;".equals(descriptor)) {

                if (classVisitor != null) {
                    classVisitor.markTransformed();
                }
                mv.visitMethodInsn(INVOKESTATIC,
                    "com/mockdatetime/agent/MockTimeConfig",
                    "getMockedLocalDateTime",
                    "()Ljava/time/LocalDateTime;",
                    false);
                return;
            }

            // Intercept: LocalDate.now()
            if (opcode == INVOKESTATIC && "java/time/LocalDate".equals(owner) &&
                "now".equals(name) && "()Ljava/time/LocalDate;".equals(descriptor)) {

                if (classVisitor != null) {
                    classVisitor.markTransformed();
                }
                mv.visitMethodInsn(INVOKESTATIC,
                    "com/mockdatetime/agent/MockTimeConfig",
                    "getMockedLocalDate",
                    "()Ljava/time/LocalDate;",
                    false);
                return;
            }

            // Intercept: LocalTime.now()
            if (opcode == INVOKESTATIC && "java/time/LocalTime".equals(owner) &&
                "now".equals(name) && "()Ljava/time/LocalTime;".equals(descriptor)) {

                if (classVisitor != null) {
                    classVisitor.markTransformed();
                }
                mv.visitMethodInsn(INVOKESTATIC,
                    "com/mockdatetime/agent/MockTimeConfig",
                    "getMockedLocalTime",
                    "()Ljava/time/LocalTime;",
                    false);
                return;
            }

            // Intercept: System.currentTimeMillis()
            if (opcode == INVOKESTATIC && "java/lang/System".equals(owner) &&
                "currentTimeMillis".equals(name) && "()J".equals(descriptor)) {

                if (classVisitor != null) {
                    classVisitor.markTransformed();
                }
                mv.visitMethodInsn(INVOKESTATIC,
                    "com/mockdatetime/agent/MockTimeConfig",
                    "getMockedCurrentTimeMillis",
                    "()J",
                    false);
                return;
            }

            // Intercept: Clock.millis() - used by LocalDateTime/LocalDate/LocalTime
            if (opcode == INVOKEVIRTUAL && owner.startsWith("java/time/Clock") &&
                "millis".equals(name) && "()J".equals(descriptor)) {

                if (classVisitor != null) {
                    classVisitor.markTransformed();
                }
                // Pop the Clock instance
                mv.visitInsn(POP);
                mv.visitMethodInsn(INVOKESTATIC,
                    "com/mockdatetime/agent/MockTimeConfig",
                    "getMockedCurrentTimeMillis",
                    "()J",
                    false);
                return;
            }

            // Intercept: Clock.instant() - also used by LocalDateTime
            if (opcode == INVOKEVIRTUAL && owner.startsWith("java/time/Clock") &&
                "instant".equals(name) && "()Ljava/time/Instant;".equals(descriptor)) {

                if (classVisitor != null) {
                    classVisitor.markTransformed();
                }
                // Pop the Clock instance and call getMockedInstant()
                mv.visitInsn(POP);
                mv.visitMethodInsn(INVOKESTATIC,
                    "com/mockdatetime/agent/MockTimeConfig",
                    "getMockedInstant",
                    "()Ljava/time/Instant;",
                    false);
                return;
            }

            super.visitMethodInsn(opcode, owner, name, descriptor, isInterface);
        }
    }
}
