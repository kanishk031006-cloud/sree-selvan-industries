import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Bot, CheckCircle2 } from "lucide-react";
import { phase4Api } from "@shared/api/phase4Api";
import { PageHeader } from "@shared/components/dashboard/PageHeader";
import { Badge } from "@shared/components/ui/badge";
import { Button } from "@shared/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@shared/components/ui/card";

export function AiEnquiriesAdminPage() {
  const queryClient = useQueryClient();

  const enquiriesQuery = useQuery({
    queryKey: ["admin-ai-enquiries"],
    queryFn: () => phase4Api.listEnquiries(0, 30),
  });

  const validateMutation = useMutation({
    mutationFn: (id: string) => phase4Api.validateEnquiry(id),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ["admin-ai-enquiries"] });
    },
  });

  return (
    <div className="space-y-6">
      <PageHeader
        title="AI Enquiries & Spec Validation"
        description="Review AI-extracted customer fabrication specifications and validate them for formal quotation."
      />

      <Card className="border-[#E2E8F0]">
        <CardHeader>
          <CardTitle className="flex items-center gap-2 text-base">
            <Bot className="h-4 w-4 text-[#2563EB]" />
            Enquiries ({enquiriesQuery.data?.totalElements ?? 0})
          </CardTitle>
        </CardHeader>
        <CardContent>
          {enquiriesQuery.isError ? (
            <p className="text-sm text-[#DC2626]">Sign in as Owner, Admin, or Manager to view AI enquiries.</p>
          ) : (enquiriesQuery.data?.items ?? []).length === 0 ? (
            <p className="text-sm text-[#64748B]">No AI enquiries submitted yet.</p>
          ) : (
            <div className="divide-y divide-[#E2E8F0]">
              {enquiriesQuery.data!.items.map((enq) => (
                <div key={enq.id} className="flex flex-wrap items-center justify-between gap-4 py-3">
                  <div>
                    <div className="flex items-center gap-2">
                      <span className="font-medium text-[#0F172A]">{enq.enquiryNumber}</span>
                      <Badge variant={enq.specValidated ? "success" : "warning"}>{enq.status}</Badge>
                      <Badge variant="neutral">{enq.sourceChannel}</Badge>
                    </div>
                    <p className="text-xs text-[#64748B]">
                      {enq.customerName} • {enq.productCategoryName ?? "Custom"} •{" "}
                      {enq.materialPreference ?? "Material TBD"} • {enq.deliveryLocationText ?? "Location TBD"}
                    </p>
                  </div>
                  {!enq.specValidated && (
                    <Button
                      size="sm"
                      variant="outline"
                      disabled={validateMutation.isPending}
                      onClick={() => validateMutation.mutate(enq.id)}
                    >
                      <CheckCircle2 className="mr-1.5 h-3.5 w-3.5" />
                      Validate Specs
                    </Button>
                  )}
                </div>
              ))}
            </div>
          )}
        </CardContent>
      </Card>
    </div>
  );
}
