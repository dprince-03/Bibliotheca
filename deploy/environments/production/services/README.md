CI writes one `<service>.yaml` here per deploy, holding only `image.tag` (the Git commit SHA). Argo CD then syncs production.
