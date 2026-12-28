package contracts

import (
	"strings"
	"testing"

	"google.golang.org/protobuf/proto"
	"google.golang.org/protobuf/types/descriptorpb"
)

// file builds a contract file: each message is "Name comment", with an envelope unless the
// comment starts with "-".
func file(path, pkg string, messages ...[2]string) *descriptorpb.FileDescriptorProto {
	f := &descriptorpb.FileDescriptorProto{
		Name: proto.String(path), Package: proto.String(pkg),
		SourceCodeInfo: &descriptorpb.SourceCodeInfo{},
	}
	for i, m := range messages {
		msg := &descriptorpb.DescriptorProto{Name: proto.String(m[0])}
		comment := m[1]
		if strings.HasPrefix(comment, "-") {
			comment = strings.TrimPrefix(comment, "-")
		} else {
			msg.Field = append(msg.Field, &descriptorpb.FieldDescriptorProto{
				Name: proto.String("envelope"), Number: proto.Int32(1), TypeName: proto.String(envelopeType),
			})
		}
		f.MessageType = append(f.MessageType, msg)
		f.SourceCodeInfo.Location = append(f.SourceCodeInfo.Location, &descriptorpb.SourceCodeInfo_Location{
			Path: []int32{4, int32(i)}, LeadingComments: proto.String(" " + comment + "\n"),
		})
	}
	return f
}

func check(files ...*descriptorpb.FileDescriptorProto) ([]Name, []string) {
	return FromDescriptors(&descriptorpb.FileDescriptorSet{File: files})
}

func TestGoodNamesPass(t *testing.T) {
	names, problems := check(
		file("bibliotheca/borrow/v1/events.proto", "bibliotheca.borrow.v1",
			[2]string{"LoanStarted", "Topic: borrow.loan.started.v1. Listeners: notification."},
			[2]string{"Copy", "-A part of another message."}),
		file("bibliotheca/invoice/v1/events.proto", "bibliotheca.invoice.v1",
			[2]string{"Issued", "Topic: invoice.issued.v1. The thing may be the service's own record."}),
		file("bibliotheca/files/v1/jobs.proto", "bibliotheca.files.v1",
			[2]string{"ScanRequested", "Queue: files.scan.requested.v1. Sent by files."}))
	if len(problems) > 0 || len(names) != 3 {
		t.Fatalf("names %v, problems %v", names, problems)
	}
	if names[0].Name != "borrow.loan.started.v1" || names[0].Kind != Event || names[2].Kind != Job {
		t.Fatalf("names %v", names)
	}
}

func TestBadNamesAreReported(t *testing.T) {
	cases := map[string]*descriptorpb.FileDescriptorProto{
		"no name":         file("bibliotheca/borrow/v1/events.proto", "bibliotheca.borrow.v1", [2]string{"LoanStarted", "A loan started."}),
		"another service": file("bibliotheca/notification/v1/jobs.proto", "bibliotheca.notification.v1", [2]string{"Push", "Queue: push.send.requested.v1."}),
		"wrong version":   file("bibliotheca/borrow/v2/events.proto", "bibliotheca.borrow.v2", [2]string{"LoanStarted", "Topic: borrow.loan.started.v1."}),
		"upper case":      file("bibliotheca/borrow/v1/events.proto", "bibliotheca.borrow.v1", [2]string{"LoanStarted", "Topic: borrow.Loan.started.v1."}),
		"job not request": file("bibliotheca/files/v1/jobs.proto", "bibliotheca.files.v1", [2]string{"Scan", "Queue: files.scan.done.v1."}),
		"event requested": file("bibliotheca/files/v1/events.proto", "bibliotheca.files.v1", [2]string{"Scan", "Topic: files.scan.requested.v1."}),
		"queue in events": file("bibliotheca/files/v1/events.proto", "bibliotheca.files.v1", [2]string{"Scan", "Queue: files.scan.requested.v1."}),
		"no envelope":     file("bibliotheca/files/v1/events.proto", "bibliotheca.files.v1", [2]string{"Ready", "-Topic: files.file.ready.v1."}),
	}
	for name, f := range cases {
		if _, problems := check(f); len(problems) == 0 {
			t.Errorf("%s: no problem reported", name)
		}
	}
}

func TestTheEnvelopeMustBeField1(t *testing.T) {
	f := file("bibliotheca/borrow/v1/events.proto", "bibliotheca.borrow.v1", [2]string{"LoanStarted", "Topic: borrow.loan.started.v1."})
	f.MessageType[0].Field[0].Number = proto.Int32(2)
	if _, problems := check(f); len(problems) != 1 || !strings.Contains(problems[0], "field 1") {
		t.Fatalf("problems %v", problems)
	}
}

func TestANameIsDeclaredOnce(t *testing.T) {
	_, problems := check(file("bibliotheca/borrow/v1/events.proto", "bibliotheca.borrow.v1",
		[2]string{"LoanStarted", "Topic: borrow.loan.started.v1."},
		[2]string{"LoanBegan", "Topic: borrow.loan.started.v1."}))
	if len(problems) != 1 || !strings.Contains(problems[0], "also declared") {
		t.Fatalf("problems %v", problems)
	}
}

func TestTheCatalogueExpandsShortNames(t *testing.T) {
	doc := "| Event | Producer |\n| --- | --- |\n" +
		"| `users.role.granted.v1` / `revoked.v1` | users |\n" +
		"| `payments.payment.succeeded.v1` / `failed.v1` / `refunded.v1` | payments |\n" +
		"| `membership.started.v1` / `ended.v1` | membership |\n" +
		"| Not a name | `borrow.loan.started.v1` in another column |\n"
	got := strings.Join(FromCatalogue(doc), " ")
	want := "users.role.granted.v1 users.role.revoked.v1 payments.payment.succeeded.v1 payments.payment.failed.v1 payments.payment.refunded.v1 membership.started.v1 membership.ended.v1"
	if got != want {
		t.Fatalf("got  %s\nwant %s", got, want)
	}
}

func TestCompareFindsBothSides(t *testing.T) {
	problems := Compare([]Name{{Name: "a.b.c.v1", File: "x"}}, []string{"a.b.d.v1"})
	if len(problems) != 2 {
		t.Fatalf("problems %v", problems)
	}
}

func TestCodeMayQuoteOnlyDeclaredNames(t *testing.T) {
	declared := []Name{{Name: "audit.action.recorded.v1"}}
	src := `static final String TOPIC = "audit.action.recorded.v1";
static final String TYPO = "audit.action.recordd.v1";
String other = "org.springframework.boot.v1"; // not a service`
	problems := InCode("Listener.java", src, declared)
	if len(problems) != 1 || !strings.Contains(problems[0], "Listener.java:2") {
		t.Fatalf("problems %v", problems)
	}
}
