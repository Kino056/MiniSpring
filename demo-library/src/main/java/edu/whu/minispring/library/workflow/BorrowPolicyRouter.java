package edu.whu.minispring.library.workflow;

import edu.whu.minispring.core.annotation.Component;
import edu.whu.minispring.library.domain.BorrowerRole;

import java.util.Objects;

/**
 * Chooses the loan-period policy for each request. Both strategies are injected
 * by concrete type so the router adds a role switch without the workflow knowing
 * the individual policies.
 */
@Component
public final class BorrowPolicyRouter {

    private final StudentPolicy studentPolicy;
    private final TeacherPolicy teacherPolicy;

    public BorrowPolicyRouter(StudentPolicy studentPolicy, TeacherPolicy teacherPolicy) {
        this.studentPolicy = Objects.requireNonNull(studentPolicy, "studentPolicy must not be null");
        this.teacherPolicy = Objects.requireNonNull(teacherPolicy, "teacherPolicy must not be null");
    }

    public BorrowPolicy route(BorrowerRole role) {
        Objects.requireNonNull(role, "role must not be null");
        return switch (role) {
            case STUDENT -> studentPolicy;
            case TEACHER -> teacherPolicy;
        };
    }
}
