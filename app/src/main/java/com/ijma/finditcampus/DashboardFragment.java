package com.ijma.finditcampus;

// Public board showing open reports from all signed-in users.
public class DashboardFragment extends ItemListFragment {
    @Override protected boolean isMyReports() { return false; }
}
