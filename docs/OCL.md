# OCL Constraints

## Member

```
context Member
inv uniqueEmail: Member.allInstances()->isUnique(email)
```
Enforced in: @Column(unique=true) + check in MemberService.register

## Member::deactivate()

```
context Member::deactivate()
pre isActive: self.active
post inactive: not self.active
```
Enforced in: MemberService.deactivate

## Book

```
context Book
inv validCopies: self.availableCopies >= 0 and self.availableCopies <= self.totalCopies
```
Enforced in: @Check on Book + BookService.update

## Book

```
context Book
inv uniqueIsbn: Book.allInstances()->isUnique(isbn)
```
Enforced in: @Column(unique=true) + BookService.add

## Book::borrowCopy()

```
context Book::borrowCopy()
pre copyAvailable: self.active and self.availableCopies > 0
post oneLess: self.availableCopies = self.availableCopies@pre - 1
```
Enforced in: BookService.borrowCopy

## Book::deactivate()

```
context Book::deactivate()
pre noBorrowedCopies: self.availableCopies = self.totalCopies
```
Enforced in: BookService.deactivate

## Loan

```
context Loan
inv validDates: self.dueDate > self.borrowDate
```
Enforced in: @Check on Loan

## LoanService::borrow(memberId, bookId)

```
context LoanService::borrow(memberId, bookId)
pre activeMember: member.active
pre maxThreeLoans: member.loans->select(returnDate.oclIsUndefined())->size() < 3
pre noUnpaidFines: member.fines->forAll(paid)
```
Enforced in: LoanService.borrow

## LoanService::returnBook(id)

```
context LoanService::returnBook(id)
pre notReturned: loan.returnDate.oclIsUndefined()
post lateFine: today > loan.dueDate implies Fine.allInstances()->exists(loanId = loan.id)
```
Enforced in: LoanService.returnBook

## Fine

```
context Fine
inv positiveAmount: self.amount > 0
inv oneFinePerLoan: Fine.allInstances()->isUnique(loanId)
```
Enforced in: @Check / @Column(unique=true) + FineService.create

## Fine::pay()

```
context Fine::pay()
pre notPaid: not self.paid
post isPaid: self.paid
```
Enforced in: FineService.pay

