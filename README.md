# Aplikacja modlitwy wstawienniczej

Aplikacja - panel administratora do zarządzania i wysyłania intencji przesyłanych do grupy modlitwy wstawienniczej Salezjańskiego Duszpasterstwa Akademickiego MOST.
Jest to przepisanie projektu modlitwa-wstawiennicza-projekt, ale w Springu i Postgresql.

### Idea

Moim celem było usprawnienie projektu napisanego w Google Apps Script. Miał on dość poważny problem - wszystkie pola w arkuszu kalkulacyjnym są modyfikowalne, przez co bardzo łatwo można 
spowodować, że dane nie będą spójne. Stworzenie interfejsu REST pozwala na rozwiązanie problemu, ponieważ nie będzie się dało przez przypadek spowodować niespójności danych. 

### Funkcjonalności

Panel administratora ma następujące funkcjonalności:
 - baza intencji (w tym celu aplikacja pobiera wiadomości ze skrzynki mailowej za pomocą protokołu IMAP, na które one przychodzą, i odpowiednio je parsuje tak, by dodać je do bazy danych)
 - zarządzanie bazą osób omadlających
 - przydzielanie intencji w danym tygodniu do omadlającego
 - wysyłanie maili, które informują uczestników inicjatywy o przydzielonych im intencjach

### Dalsze kroki

W kolejnym kroku chcę stworzyć panel administratora, który pozwoliłby na łatwe zarządzanie intencjami przez administratora
