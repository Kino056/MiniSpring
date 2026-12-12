package edu.whu.minispring.library.workflow;

import edu.whu.minispring.core.annotation.Component;
import edu.whu.minispring.library.domain.BorrowerRole;

/** Student loan period: 14 days. */
@Component
public final class StudentPolicy implements BorrowPolicy {

    @Override
    public BorrowerRole supportedRole() {
        return BorrowerRole.STUDENT;
    }

    @Override
    public int loanDays() {
        return 14;
    }
}
