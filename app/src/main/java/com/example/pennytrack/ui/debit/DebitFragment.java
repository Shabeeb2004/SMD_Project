package com.example.pennytrack.ui.debit;

import com.example.pennytrack.ui.common.TransactionListFragment;
import com.example.pennytrack.utils.Constants;

public class DebitFragment extends TransactionListFragment {
    @Override
    protected String getType() {
        return Constants.TYPE_EXPENSE;
    }
}
