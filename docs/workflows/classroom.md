# classroom workflow

Runs classes, assignments and materials for schools.

**Planned.** Slice 10. Steps, paths and refusals can change when it is built.

## The whole workflow

```mermaid
sequenceDiagram
  participant SA as School admin
  participant C as classroom
  participant N as notification
  participant T as Teacher
  participant S as Student
  participant B as borrow
  participant R as reading
  Note over SA: The school is registered and approved in library
  SA->>C: Import levels, classes and students
  C->>C: Check each row and report errors
  C-)N: Invitations
  S->>C: Accept
  C-)B: classroom.enrolment.activated.v1
  T->>C: Assign a book with a due date
  C-)N: classroom.assignment.created.v1
  N-)S: New assignment
  S->>B: Open the book through the class licence
  S->>R: Read
  R-)C: Reading events
  T->>C: See progress on the books they assigned
```

## Contents

- [Set up the school: levels, classes, imports](#set-up-the-school-levels-classes-imports)
- [Join a class: enrolments](#join-a-class-enrolments)
- [Set an assignment: assignments](#set-an-assignment-assignments)
- [Share material: materials](#share-material-materials)
- [See progress: reports](#see-progress-reports)
- [Set school rules: rules](#set-school-rules-rules)
- [Move to another school: transfers](#move-to-another-school-transfers)
- [Leave or graduate](#leave-or-graduate)

## Set up the school: `levels`, `classes`, `imports`

Started by: a school admin.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is the school approved in<br/>library?"}
  s0 --> s1
  r1("Refused until it is")
  s1 -->|No| r1
  s2["Upload a file of levels,<br/>classes and students"]
  s1 -->|Yes| s2
  s3["Check each row"]
  s2 --> s3
  s4{"Are some rows wrong?"}
  s3 --> s4
  r4("A report says which, and the<br/>rest continue")
  s4 -->|Yes| r4
  s5(["Classes are ready and<br/>invitations go out"])
  s4 -->|No| s5
```

## Join a class: `enrolments`

Started by: a student.

```mermaid
flowchart TD
  s0(["Request"])
  s1["Receive an invitation, or<br/>activate what the school<br/>offers"]
  s0 --> s1
  s2{"Does the student accept?"}
  s1 --> s2
  r2("Nobody joins without<br/>accepting")
  s2 -->|No| r2
  s3[/"Event:<br/>classroom.enrolment.activated.v1,<br/>for borrow and<br/>notification"/]
  s2 -->|Yes| s3
  s4(["Class books open for this<br/>student"])
  s3 --> s4
```

- The school creates accounts for primary pupils, and invites a parent to link.

## Set an assignment: `assignments`

Started by: a teacher.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Does the teacher teach<br/>this class?"}
  s0 --> s1
  r1("Refused")
  s1 -->|No| r1
  s2["Choose a book, a due<br/>date, and chapters if<br/>needed"]
  s1 -->|Yes| s2
  s3[/"Event:<br/>classroom.assignment.created.v1,<br/>for notification"/]
  s2 --> s3
  s4(["Students are told"])
  s3 --> s4
```

## Share material: `materials`

Started by: a teacher.

```mermaid
flowchart TD
  s0(["Request"])
  s1["Add a document, e-book or<br/>link, by subject"]
  s0 --> s1
  s2{"Does the teacher confirm<br/>the right to share it?"}
  s1 --> s2
  r2("Not shared")
  s2 -->|No| r2
  s3(["The class can open it"])
  s2 -->|Yes| s3
```

- Staff can take it down.

## See progress: `reports`

Started by: a teacher, school admin or parent.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is it a teacher?"}
  s0 --> s1
  r1("Progress on the books they<br/>assigned")
  s1 -->|Yes| r1
  s2{"Is it a school admin?"}
  s1 -->|No| s2
  r2("How the whole school uses it")
  s2 -->|Yes| r2
  s3{"Is it a parent, with<br/>access allowed?"}
  s2 -->|No| s3
  r3("Refused")
  s3 -->|No| r3
  s4(["My child's assigned books<br/>and progress"])
  s3 -->|Yes| s4
```

- At a university, parent access is off. The school must turn it on, and the student must agree.

## Set school rules: `rules`

Started by: a school admin.

```mermaid
flowchart TD
  s0(["Request"])
  s1["Set loan rules, age<br/>ratings by level, offline<br/>downloads and parent<br/>access"]
  s0 --> s1
  s2(["Used from now on"])
  s1 --> s2
```

## Move to another school: `transfers`

Started by: a school, on request.

```mermaid
flowchart TD
  s0(["Request"])
  s1["Send the student's<br/>profile to the new school"]
  s0 --> s1
  s2{"Does the new school<br/>accept?"}
  s1 --> s2
  r2("Nothing moves")
  s2 -->|No| r2
  s3[/"Event:<br/>classroom.student.transferred.v1"/]
  s2 -->|Yes| s3
  s4(["The student belongs to<br/>the new school"])
  s3 --> s4
```

## Leave or graduate

Started by: a school admin.

```mermaid
flowchart TD
  s0(["Request"])
  s1["End the enrolment, and<br/>keep an attendance record"]
  s0 --> s1
  s2[/"Event:<br/>classroom.student.graduated.v1,<br/>for borrow, notification<br/>and analytics"/]
  s1 --> s2
  s3(["Class access ends. The<br/>account and notes stay<br/>with the person"])
  s2 --> s3
```

---

[All workflows](README.md) · Service: [`services/classroom`](../../services/classroom/README.md) · Contract: [`contracts/openapi/classroom/v1.yaml`](../../contracts/openapi/classroom/v1.yaml)
