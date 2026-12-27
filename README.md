# Department Course Timetable Management System

Java console application that reads course, instructor, room and constraint files and generates weekly timetables for year groups 1-4.

## Team
| Name | GitHub |
| --- | --- |
| Bugrahan KOCASLAN | @admbugraa |
| Furkan KORPE | @Furknkrp |

## Requirements
- Java 25 or later
- External libraries: none

## How to Compile and Run
From the repository root:

    javac -d out src/*.java
    java -cp out Main

In IntelliJ IDEA: open the folder, mark `src` as Sources Root, select JDK 25 and run `Main`.

## Input Files
| File | Format | Content |
| --- | --- | --- |
| data/courses.csv | CSV | Courses and curriculum |
| data/instructors.txt | TXT | Instructor availability |
| data/rooms.csv | CSV | Rooms and laboratories |
| data/constraints.txt | TXT | Special scheduling requests |

The file formats are described in Section 5 of the SRS.

## Using the Application
| Menu option | What it does |
| --- | --- |
| 1 | Load input data from data/ |
| 2 | Generate timetable automatically (Screen 3) |
| 3 | View timetable by year group |
| 4 | View all scheduled sessions |
| 5 | View unscheduled sessions and warnings |
| 6 | Modify / remove an assignment (Screen 6) |
| 7 | Generate classroom request email |
| 8 | Save timetable to file |
| 0 | Exit |

## Outputs
Generated files are saved in `output/`: timetables, unscheduled sessions report, classroom request emails.

## Repository Structure
    docs/requirements/   SRS versions
    docs/design/         SDD versions and diagram source files
    docs/testing/        Test results
    docs/checkpoints/    Checkpoint reports
    data/                Input files
    src/                 Java source code
    output/              Generated timetables and emails

## Versions
| Version | Tag | Date | Summary |
| --- | --- | --- | --- |
| Code v1 | code-v1 | 10.11.2026 | Project skeleton and main menu |
| Code v2 | code-v2 | 29.11.2026 | Input file reading and validation |
| Code v3 | code-v3 | 01.12.2026 | Automatic scheduling algorithm and hard constraints |
| Code v4 | code-v4 | 02.12.2026 | Weekly timetable grid, unscheduled report and soft constraints |
| Code v5 | code-v5 | 10.12.2026 | Manual timetable modification, extra checks and algorithm improvements |
| Code v6 | code-v6 | 21.12.2026 | Classroom request emails, file export and manual testing |
| Final | final | 27.12.2026 | Final SRS, SDD with diagrams, test results and demo video |

## Known Limitations
- The First-Fit algorithm does not backtrack or swap already scheduled courses.

## Documents
- SRS: docs/requirements/SRS-final.pdf
- SDD: docs/design/SDD-final.pdf
- Test results: docs/testing/Test-Results.pdf
- Demo video: https://drive.google.com/file/d/1szXE3qjY4ipm-rWE0F3l0sz1SZj4qhQs/view?usp=sharing
