# MAD lecture-slide alignment for FindIt Campus

The app uses the course concepts in the context of one complete lost-and-found product. The official semester-project guideline requires Lab 1–12 coverage. The lecture slides below are used where they support those required features.

| Lecture slide topic | App implementation |
|---|---|
| Android Studio debugger | The included testing checklist gives repeatable test paths; use Android Studio breakpoints and Logcat when checking failures. |
| App testing | `app/src/test/.../ItemTest.java` contains local JUnit tests for the Item model and its Firestore map fields. Device flows are listed in `TESTING_CHECKLIST.md`. |
| Android Support Library | Activities use `AppCompatActivity`; fragments use AndroidX Fragment; the app uses RecyclerView, CardView, Material Components and AndroidX support APIs. |
| Buttons and clickable images | Buttons use `setOnClickListener`; report cards and their image area open the item details screen. |
| Menus and pickers | The three-dot `ImageButton` opens a `PopupMenu` inflated from `res/menu/home_menu.xml`; report date/time use `DatePickerDialog` and `TimePickerDialog`. |
| User navigation | Dashboard/My Reports/Profile are sibling bottom-navigation sections; details and report forms are child screens; Android Back returns through the task stack; toolbar Up follows the declared parent in the manifest. |
| RecyclerView | `ItemAdapter` creates/binds `ItemViewHolder` rows using `item_card.xml`; the list supports search and filters. |

## Important distinction

The course project guideline explicitly asks for Labs 1–12. Topics from other lesson decks (for example Broadcasts and Services) are not listed as mandatory items in the retrieved semester-project guideline, so they have not been added as unrelated features. The project remains focused on the required lost-and-found workflow and beginner-friendly Java/XML code.
