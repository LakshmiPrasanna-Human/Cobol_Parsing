IDENTIFICATION DIVISION.
       PROGRAM-ID. HELLO-WORLD.
       AUTHOR. YOUR-NAME.
       
       ENVIRONMENT DIVISION.
       
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01  WS-NAME           PIC X(20) VALUE 'COBOL Parser Test'.
       01  WS-COUNTER        PIC 9(3) VALUE 0.
       
       PROCEDURE DIVISION.
           DISPLAY 'Hello from ' WS-NAME.
           MOVE 100 TO WS-COUNTER.
           DISPLAY 'Counter value: ' WS-COUNTER.
           STOP RUN.