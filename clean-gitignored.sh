#!/usr/bin/env bash
# Run this from the root of the repo, on EACH branch you need to clean.
# It untracks everything matched by .gitignore (keeping the files on disk)
# and commits the result.
#
# Usage:
#   git checkout <branch>
#   ./clean-gitignored.sh

set -e

echo "Current branch: $(git branch --show-current)"
echo "Make sure this is the branch you want to clean. Ctrl+C now if not..."
sleep 3

# Untrack everything matched by .gitignore, without deleting local files
git rm -r --cached . > /dev/null
git add .

# Show what's about to change (sanity check before committing)
git status

echo
read -p "Does this look right? Commit these changes? (y/n) " confirm
if [ "$confirm" != "y" ]; then
    echo "Aborted. Nothing was committed."
    exit 1
fi

git commit -m "chore: remove files now covered by .gitignore from tracking"
echo "Done. Review with 'git show --stat HEAD', then push when ready:"
echo "  git push origin $(git branch --show-current)"
