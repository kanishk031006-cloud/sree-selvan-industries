import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Bell, CheckCheck } from "lucide-react";
import { notificationsApi } from "@shared/api/erpApi";
import { PageHeader } from "@shared/components/dashboard/PageHeader";
import { Badge } from "@shared/components/ui/badge";
import { Button } from "@shared/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@shared/components/ui/card";

export function NotificationsCenterPage() {
  const queryClient = useQueryClient();
  const notifQuery = useQuery({
    queryKey: ["notifications-center"],
    queryFn: () => notificationsApi.list(),
  });

  const markReadMut = useMutation({
    mutationFn: (id: string) => notificationsApi.markRead(id),
    onSuccess: () => void queryClient.invalidateQueries({ queryKey: ["notifications-center"] }),
  });

  const markAllMut = useMutation({
    mutationFn: () => notificationsApi.markAllRead(),
    onSuccess: () => void queryClient.invalidateQueries({ queryKey: ["notifications-center"] }),
  });

  return (
    <div className="space-y-6">
      <PageHeader
        title="Notification Center"
        description="Real-time quotations, orders, production QC, payment receipts, and dispatch alerts."
        actions={
          <Button
            size="sm"
            variant="outline"
            disabled={markAllMut.isPending || (notifQuery.data?.unreadCount ?? 0) === 0}
            onClick={() => markAllMut.mutate()}
          >
            <CheckCheck className="mr-1.5 h-4 w-4" /> Mark All Read ({notifQuery.data?.unreadCount ?? 0})
          </Button>
        }
      />

      <Card className="border-[#E2E8F0]">
        <CardHeader>
          <CardTitle className="flex items-center gap-2 text-base">
            <Bell className="h-4 w-4 text-[#F97316]" />
            Alerts Feed ({notifQuery.data?.items.length ?? 0})
          </CardTitle>
        </CardHeader>
        <CardContent className="divide-y divide-[#E2E8F0]">
          {(notifQuery.data?.items ?? []).length === 0 ? (
            <p className="py-6 text-sm text-[#64748B]">No notifications recorded yet.</p>
          ) : (
            notifQuery.data!.items.map((n) => (
              <div key={n.id} className="flex flex-wrap items-center justify-between gap-3 py-3 text-xs">
                <div>
                  <div className="flex items-center gap-2">
                    <span className="font-semibold text-[#0F172A]">{n.title}</span>
                    <Badge variant={n.read ? "neutral" : "default"}>{n.category}</Badge>
                    {!n.read && <Badge variant="warning">Unread</Badge>}
                  </div>
                  <p className="mt-1 text-[#475569]">{n.message}</p>
                </div>
                {!n.read && (
                  <Button size="sm" variant="outline" onClick={() => markReadMut.mutate(n.id)}>
                    Mark Read
                  </Button>
                )}
              </div>
            ))
          )}
        </CardContent>
      </Card>
    </div>
  );
}
