package com.ijma.finditcampus;

// Shows the signed-in user's own reports, including resolved reports.
public class MyReportsFragment extends ItemListFragment {
    @Override protected boolean isMyReports() { return true; }
}
