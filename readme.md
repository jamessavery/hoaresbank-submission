## James Savery submission

- This is a fork of another [previous submission](https://github.com/jamessavery/quilter-book-assignment).
- You can find the original requirements of that [submission here](docs/Android_Code_Challenge.pdf).
- I believe the re-submission of a previous project to be appropriate; given that the requirements align on the basis of "demonstrate list of items, where by clicking on an item will show more details".
- As per the previous requirements, I used MVVM & RxJava. While Coroutines are my standard for modern Android development, I chose RxJava for the data layer, converting it to Flows in the ViewModel to demonstrate interoperability and clean separation of concerns.
- I decided to tackle this with Pagination (via Paging3) to handle large datasets efficiently; while complex to set up & test, it ensures optimal memory usage as well as infinite scrolling.
- I've followed a simple material3 design alongside the standard android pattern of MVVM Clean architecture. I also expanded on the original requirements by making use of Chips for additional book tabs.
- Look for "D_N" spread across the project (Ie Cmnd+Shift+F), these depict "Developer Notes" and indicate my thought process during development.

### Testing
- For testing I've ensured to cover the basics pertaining to the base of the testing pyramid.
- But to add some bells & whistles for this submission, I've added an integration test in the form of OpenLibraryApiTest which verifies the entire network stack (Retrofit, OkHttp, Serialization) using MockWebServer.
- I believe my included tests deliver High RoI by targeting critical failure points; while avoiding brittle, high-maintenance UI tests.

### Security
- I've also added some basic security tweaks, but this is more of a subject we'll discuss in person.
- Since the API is public, there are no API keys to secure. 
- However, in production, I would implement SSL Pinning to prevent MitM attacks, and Proguard rules to ensure Prod builds survive minification.