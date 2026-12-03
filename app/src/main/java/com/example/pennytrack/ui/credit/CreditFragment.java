package com.example.pennytrack.ui.credit;

import com.example.pennytrack.ui.common.TransactionListFragment;
import com.example.pennytrack.utils.Constants;

public class CreditFragment extends TransactionListFragment {
    @Override
    protected String getType() {
        return Constants.TYPE_INCOME;
    }
}
