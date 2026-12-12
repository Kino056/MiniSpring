package edu.whu.minispring.library.workflow;

import edu.whu.minispring.library.domain.BorrowerRole;

/** Strategy for computing the loan period of a borrower category. */
public interface BorrowPolicy {

    BorrowerRole supportedRole();

    int loanDays();
}
