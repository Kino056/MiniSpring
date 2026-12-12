package edu.whu.minispring.library.workflow;

import edu.whu.minispring.core.annotation.Component;
import edu.whu.minispring.library.domain.BorrowerRole;

/** Teacher loan period: 30 days. */
@Component
public final class TeacherPolicy implements BorrowPolicy {

    @Override
    public BorrowerRole supportedRole() {
        return BorrowerRole.TEACHER;
    }

    @Override
    public int loanDays() {
        return 30;
    }
}
